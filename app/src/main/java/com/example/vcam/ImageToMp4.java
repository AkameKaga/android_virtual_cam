package com.example.vcam;

import android.graphics.Bitmap;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import java.io.IOException;
import java.nio.ByteBuffer;

public class ImageToMp4 {
    private static byte clamp(int v) {
        if (v < 0) return 0;
        if (v > 255) return (byte) 255;
        return (byte) v;
    }

    public static void encode(Bitmap bitmap, String outPath, int width, int height, int seconds, int fps) throws IOException {
        int w = (width % 2 != 0) ? (width - 1) : width;
        int h = (height % 2 != 0) ? (height - 1) : height;
        if (w <= 0 || h <= 0) {
            throw new IOException("尺寸不对: " + w + "x" + h);
        }

        MediaCodec encoder = MediaCodec.createEncoderByType("video/avc");
        MediaFormat format = MediaFormat.createVideoFormat("video/avc", w, h);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        format.setInteger(MediaFormat.KEY_BIT_RATE, w * h * 3);
        format.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        encoder.start();

        byte[] yuv = bitmapToI420(bitmap, w, h);
        MediaMuxer muxer = new MediaMuxer(outPath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
        int totalFrames = Math.max(seconds * fps, fps);
        long frameDurationUs = 1000000L / fps;

        int frameIndex = 0;
        int trackIndex = -1;
        boolean inputDone = false;
        boolean muxerStarted = false;

        try {
            while (true) {
                if (!inputDone) {
                    int inIndex = encoder.dequeueInputBuffer(10000L);
                    if (inIndex >= 0) {
                        ByteBuffer inputBuffer = encoder.getInputBuffer(inIndex);
                        if (inputBuffer == null) {
                            throw new IOException("getInputBuffer 返回 null");
                        }
                        inputBuffer.clear();
                        int len = Math.min(inputBuffer.capacity(), yuv.length);
                        inputBuffer.put(yuv, 0, len);
                        long pts = frameIndex * frameDurationUs;
                        frameIndex++;
                        if (frameIndex >= totalFrames) {
                            encoder.queueInputBuffer(inIndex, 0, len, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inputDone = true;
                        } else {
                            encoder.queueInputBuffer(inIndex, 0, len, pts, 0);
                        }
                    }
                }

                int outIndex = encoder.dequeueOutputBuffer(bufferInfo, 10000L);
                if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (inputDone && !muxerStarted) {
                        continue;
                    }
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    trackIndex = muxer.addTrack(encoder.getOutputFormat());
                    muxer.start();
                    muxerStarted = true;
                } else if (outIndex >= 0) {
                    ByteBuffer outputBuffer = encoder.getOutputBuffer(outIndex);
                    if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        bufferInfo.size = 0;
                    }
                    if (bufferInfo.size > 0 && muxerStarted && trackIndex >= 0 && outputBuffer != null) {
                        outputBuffer.position(bufferInfo.offset);
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size);
                        muxer.writeSampleData(trackIndex, outputBuffer, bufferInfo);
                    }
                    encoder.releaseOutputBuffer(outIndex, false);
                    if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break;
                    }
                }
            }
        } finally {
            try {
                encoder.stop();
            } catch (Throwable ignored) {
            }
            try {
                encoder.release();
            } catch (Throwable ignored) {
            }
            if (muxerStarted) {
                try {
                    muxer.stop();
                } catch (Throwable ignored) {
                }
            }
            try {
                muxer.release();
            } catch (Throwable ignored) {
            }
        }
    }

    static byte[] bitmapToI420(Bitmap bitmap, int width, int height) {
        Bitmap scaled = Bitmap.createScaledBitmap(bitmap, width, height, true);
        int frameSize = width * height;
        int[] pixels = new int[frameSize];
        scaled.getPixels(pixels, 0, width, 0, 0, width, height);
        if (scaled != bitmap) {
            scaled.recycle();
        }
        int uIndex = frameSize;
        int vIndex = frameSize + (width / 2) * (height / 2);
        byte[] out = new byte[(frameSize * 3) / 2];
        int yIndex = 0;
        for (int j = 0; j < height; j++) {
            for (int i = 0; i < width; i++) {
                int pixel = pixels[j * width + i];
                int r = (pixel >> 16) & 0xff;
                int g = (pixel >> 8) & 0xff;
                int b = pixel & 0xff;
                out[yIndex++] = clamp((((66 * r + 129 * g + 25 * b + 128) >> 8) + 16));
                if ((j & 1) == 0 && (i & 1) == 0) {
                    int u = (((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128);
                    int v = (((112 * r - 94 * g - 18 * b + 128) >> 8) + 128);
                    out[uIndex++] = clamp(u);
                    out[vIndex++] = clamp(v);
                }
            }
        }
        return out;
    }
}
