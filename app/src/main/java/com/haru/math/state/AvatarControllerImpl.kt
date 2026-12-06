package com.haru.math.state

import com.haru.math.domain.model.FramingMode
import com.haru.math.domain.tutor.AvatarController
import com.haru.math.domain.tutor.HaruEmotion
import com.haru.math.domain.tutor.HaruPresentationDirective
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Estado observable del avatar; lo consume HaruAvatarWidget. */
class AvatarControllerImpl : AvatarController {

    private val _emotion = MutableStateFlow(HaruEmotion.EXPLICANDO)
    override val emotion: StateFlow<HaruEmotion> = _emotion

    private val _mouthAmplitude = MutableStateFlow(0f)
    override val mouthAmplitude: StateFlow<Float> = _mouthAmplitude

    private val _eyeTarget = MutableStateFlow(0f to 0f)
    override val eyeTarget: StateFlow<Pair<Float, Float>> = _eyeTarget

    private val _listening = MutableStateFlow(false)
    override val listening: StateFlow<Boolean> = _listening

    private val _framing = MutableStateFlow<FramingMode?>(null)
    override val framing: StateFlow<FramingMode?> = _framing

    private val _presentationDirective = MutableStateFlow<HaruPresentationDirective>(HaruPresentationDirective.NORMAL_SIDE)
    override val presentationDirective: StateFlow<HaruPresentationDirective> = _presentationDirective

    override fun setEmotion(emotion: HaruEmotion) {
        _emotion.value = emotion
    }

    override fun setMouthAmplitude(value: Float) {
        _mouthAmplitude.value = value.coerceIn(0f, 1f)
    }

    override fun setEyeTarget(x: Float, y: Float) {
        _eyeTarget.value = x.coerceIn(-1f, 1f) to y.coerceIn(-1f, 1f)
    }

    override fun setListening(active: Boolean) {
        _listening.value = active
    }

    override fun setFraming(mode: FramingMode?) {
        _framing.value = mode
    }

    override fun setPresentationDirective(directive: HaruPresentationDirective) {
        _presentationDirective.value = directive
    }
}