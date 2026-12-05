package com.haru.math.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.haru.math.data.settings.ParentalSettingsStore
import com.haru.math.data.tutor.GeminiTutorClient
import com.haru.math.data.tutor.TutorUnavailableException
import com.haru.math.data.voice.ElevenLabsVoiceCatalog
import com.haru.math.data.voice.ElevenLabsVoiceOption
import com.haru.math.data.voice.VoiceManager
import com.haru.math.data.voice.VoiceMode
import com.haru.math.domain.tutor.AvatarController
import com.haru.math.domain.tutor.HaruEmotion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

enum class ConnectionStatus { IDLE, VALIDATING, CONNECTED, ERROR }

data class OnboardingUiState(
    val geminiKey: String = "",
    val elevenLabsKey: String = "",
    val elevenLabsVoiceId: String = "",
    val voiceMode: VoiceMode = VoiceMode.SYSTEM,
    val voiceOptions: List<ElevenLabsVoiceOption> = emptyList(),
    val voicesLoading: Boolean = false,
    val pin: String = "",
    val status: ConnectionStatus = ConnectionStatus.IDLE,
    val message: String = "",
    val voiceTesting: Boolean = false,
    val qaUnlocked: Boolean = false,
    /** Nombre del niño para personalizar frases */
    val nombre: String = "",
    /** Edad del niño (4, 5, 6, 7, 8+) */
    val edad: Int? = null,
    /** Flag indicando si el onboarding infantil está completo */
    val onboardingInfantilCompleto: Boolean = false,
    /** Frase exacta que Haru está diciendo ahora: la tarjeta superior la refleja. */
    val spokenText: String = "",
    /** Espejo pedagógico de [spokenText] usado por la tarjeta "Haru te dice". */
    val haruBubbleText: String = "",
    /** Instrucción táctil concreta de la pizarra, sin tecnicismos. */
    val stageActionPrompt: String = "",
    /** Frase pedagógica tras tocar un objeto (conteo). */
    val tapNarrationTemplates: List<String> = emptyList(),
    /** Cantidad de objetos contados actualmente. */
    val objetosContados: Int = 0,
    /** Índices ya contados para evitar repeticiones. */
    val countedIndices: Set<Int> = emptySet(),
)

/** Serie de eventos del onboarding infantil. */
data class InfantilEvent(
    val nombre: String,
    val edad: Int,
)

class OnboardingViewModel(
    private val settings: ParentalSettingsStore,
    private val gemini: GeminiTutorClient,
    private val voiceCatalog: ElevenLabsVoiceCatalog?,
    private val voice: VoiceManager?,
    private val avatar: AvatarController?,
    private val voiceError: MutableStateFlow<String?>,
) : ViewModel() {

    var state by mutableStateOf(OnboardingUiState())
        private set

    private var voiceHadError = false

    init {
        val snapshot = settings.snapshot()
        state = state.copy(
            geminiKey = snapshot.geminiApiKey,
            elevenLabsKey = snapshot.elevenLabsApiKey,
            elevenLabsVoiceId = snapshot.elevenLabsVoiceId,
            voiceMode = snapshot.voiceMode,
            qaUnlocked = settings.isDeveloperUnlockEnabled.value,
            // Cargar nombre y edad si ya están guardados
            nombre = snapshot.onboardingInfantilNombre,
            edad = snapshot.onboardingInfantilEdad,
            onboardingInfantilCompleto = snapshot.onboardingInfantilCompleto,
        )
    }

    /** Llena nombre y edad desde la UI del onboarding. */
    fun onNombreYEdadGuardados(nombre: String, edad: Int) {
        settings.saveOnboardingInfantil(nombre, edad)
        state = state.copy(
            nombre = nombre,
            edad = edad,
            onboardingInfantilCompleto = true,
        )
    }

    /** Llena edad desde el selector de tarjetas (nombre se mantiene). */
    fun onEdadSeleccionada(edad: Int) {
        // Obtener nombre actual y guardar nueva edad
        val nombreActual = state.nombre
        settings.saveOnboardingInfantil(nombreActual, edad)
        state = state.copy(edad = edad)
    }

    /** Reinicia el onboarding infantil (borra datos guardados). */
    fun reiniciarOnboardingInfantil() {
        settings.clearOnboardingInfantil()
        state = state.copy(
            nombre = "",
            edad = null,
            onboardingInfantilCompleto = false,
        )
    }

    /** Genera la plantilla de narración tras tocar un objeto (conteo). */
    fun generarTapNarrationTemplates(count: Int): List<String> {
        return (1..count).map { i ->
            when (i) {
                1 -> "¡Primero tocas un objeto!"
                2 -> "¡Segunda objeto!"
                3 -> "¡Tercer objeto!"
                4 -> "¡Cuarto objeto!"
                5 -> "¡Quinto objeto!"
                else -> "Objeto número $i"
            }
        }
    }

    /** Marca un índice como ya contado para evitar repeticiones. */
    fun marcarComoContado(indice: Int) {
        val nuevoSet = state.countedIndices + indice
        state = state.copy(countedIndices = nuevoSet)
    }

    /** Reinicia el conteo de objetos. */
    fun reiniciarConteo() {
        state = state.copy(countedIndices = emptySet())
    }

    /** Llena nombre y edad desde la UI del onboarding. */
    fun onGeminiKey(value: String) {
        state = state.copy(geminiKey = value, status = ConnectionStatus.IDLE, message = "")
    }

    fun onElevenLabsKey(value: String) {
        state = state.copy(elevenLabsKey = value, message = "")
    }

    fun onVoiceId(value: String) {
        state = state.copy(elevenLabsVoiceId = value, message = "")
    }

    fun saveGeminiSettings() {
        if (state.geminiKey.isNotBlank()) settings.saveGeminiApiKey(state.geminiKey)
    }

    fun loadVoices() {
        val catalog = voiceCatalog
        if (catalog == null) {
            state = state.copy(message = "El selector de voces no está disponible.")
            return
        }
        val key = state.elevenLabsKey.ifBlank { settings.elevenLabsApiKey() }.trim()
        if (key.isBlank()) {
            state = state.copy(message = "Pega tu API Key de ElevenLabs para ver tus voces.")
            return
        }
        state = state.copy(voicesLoading = true, message = "Buscando tus voces en ElevenLabs…")
        viewModelScope.launch {
            runCatching { catalog.fetch(key) }
                .onSuccess { options ->
                    state = state.copy(
                        voiceOptions = options,
                        voicesLoading = false,
                        message = if (options.isEmpty()) "ElevenLabs no devolvió voces." else "Voces cargadas. Las femeninas aparecen primero.",
                    )
                }
                .onFailure { error ->
                    state = state.copy(
                        voicesLoading = false,
                        message = error.message?.takeIf { it.isNotBlank() } ?: "No se pudo obtener la lista de voces.",
                    )
                }
        }
    }

    fun onVoiceMode(mode: VoiceMode) {
        state = state.copy(voiceMode = mode, message = "")
        settings.saveVoiceMode(mode)
    }

    fun onPin(value: String) {
        state = state.copy(pin = value.filter { it.isDigit() }.take(4))
    }

    fun savePin() {
        if (state.pin.length == 4) {
            settings.setPin(state.pin)
            state = state.copy(message = "PIN guardado. Podrás cambiarlo desde los ajustes.")
        }
    }

    fun setDeveloperUnlockEnabled(enabled: Boolean) {
        settings.setDeveloperUnlockEnabled(enabled)
        state = state.copy(
            qaUnlocked = enabled,
            message = if (enabled) {
                "Modo Prueba activo: los 50 niveles están abiertos temporalmente."
            } else {
                "Modo Prueba desactivado. El progreso real sigue igual."
            },
        )
    }

    fun saveVoiceSettings() {
        settings.saveElevenLabs(state.elevenLabsKey, state.elevenLabsVoiceId)
        settings.saveVoiceMode(state.voiceMode)
        state = state.copy(message = "Preferencias de voz guardadas.")
    }

    fun testConnection() {
        val key = state.geminiKey.trim()
        if (key.isBlank()) {
            state = state.copy(
                status = ConnectionStatus.ERROR,
                message = "Pega tu API Key de Gemini para continuar.",
            )
            return
        }
        state = state.copy(status = ConnectionStatus.VALIDATING, message = "Haru te está saludando…")
        viewModelScope.launch {
            runCatching { gemini.testConnection(apiKeyOverride = key) }
                .onSuccess { greeting ->
                    settings.saveGeminiApiKey(key)
                    settings.saveElevenLabs(state.elevenLabsKey, state.elevenLabsVoiceId)
                    settings.saveVoiceMode(state.voiceMode)
                    settings.markOnboardingComplete()
                    voice?.speakReply(
                        raw = greeting,
                        onAmplitude = { amplitude -> avatar?.setMouthAmplitude(amplitude) },
                    )
                    state = state.copy(
                        status = ConnectionStatus.CONNECTED,
                        message = "¡Listo! Haru dice: $greeting",
                    )
                }
                .onFailure { error ->
                    state = state.copy(
                        status = ConnectionStatus.ERROR,
                        message = when (error) {
                            is TutorUnavailableException -> error.message.orEmpty()
                            else -> "No se pudo conectar. Revisa la clave e inténtalo otra vez."
                        },
                    )
                }
        }
    }

    fun testVoice() {
        val manager = voice
        if (manager == null) {
            state = state.copy(message = "La prueba de voz no está disponible en este dispositivo.")
            return
        }
        saveVoiceSettings()
        voiceError.value = null
        voiceHadError = false
        state = state.copy(voiceTesting = true, message = "Escuchando la voz de Haru…")
        avatar?.setEmotion(HaruEmotion.EUFORIA)
        manager.playTest(
            onAmplitude = { amplitude -> avatar?.setMouthAmplitude(amplitude) },
            onDone = {
                avatar?.setMouthAmplitude(0f)
                if (!voiceHadError) {
                    state = state.copy(voiceTesting = false, message = "Prueba de voz terminada.")
                }
            },
        )
    }

}
