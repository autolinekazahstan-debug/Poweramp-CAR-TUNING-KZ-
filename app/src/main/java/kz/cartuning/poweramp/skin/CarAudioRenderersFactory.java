package kz.cartuning.player;

import android.content.Context;
import android.os.Handler;

import androidx.media3.common.audio.AudioProcessor;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.decoder.ffmpeg.FfmpegAudioRenderer;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.audio.AudioRendererEventListener;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;

import java.util.ArrayList;

/**
 * Installs CAR TUNING KZ DSP in the shared PCM output path and adds the bundled
 * LGPL FFmpeg software decoder as a fallback for formats not handled by Android.
 */
@UnstableApi
public final class CarAudioRenderersFactory extends DefaultRenderersFactory {
    private final CarDspProcessor dsp;

    public CarAudioRenderersFactory(Context context, CarDspProcessor dsp) {
        super(context);
        this.dsp = dsp;
        setExtensionRendererMode(EXTENSION_RENDERER_MODE_ON);
    }

    @Override
    protected AudioSink buildAudioSink(
            Context context,
            boolean enableFloatOutput,
            boolean enableAudioOutputPlaybackParams) {
        AudioProcessor[] processors = { new CarDspAudioProcessor(dsp) };
        return new androidx.media3.exoplayer.audio.DefaultAudioSink.Builder(context)
                .setAudioProcessors(processors)
                .setEnableFloatOutput(true)
                .build();
    }

    @Override
    protected void buildAudioRenderers(
            Context context,
            int extensionRendererMode,
            MediaCodecSelector mediaCodecSelector,
            boolean enableDecoderFallback,
            AudioSink audioSink,
            Handler eventHandler,
            AudioRendererEventListener eventListener,
            ArrayList<Renderer> out) {
        super.buildAudioRenderers(
                context,
                extensionRendererMode,
                mediaCodecSelector,
                enableDecoderFallback,
                audioSink,
                eventHandler,
                eventListener,
                out);

        // MediaCodec remains first; FFmpeg is selected when the platform decoder
        // cannot handle a file. Both renderers share the app DSP output sink.
        out.add(new FfmpegAudioRenderer(eventHandler, eventListener, audioSink));
    }
}
