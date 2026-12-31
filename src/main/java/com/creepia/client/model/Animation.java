package com.creepia.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Animation {
    public static final int ROTATION = 0, POSITION = 1, SCALE = 2;

    final float length;
    private final boolean loop;
    private final List<Track> tracks = new ArrayList<>();
    @Nullable
    private final Steps face, sword, hood;

    Animation(JsonObject json) {
        length = json.get("length").getAsFloat();
        loop = json.has("loop");
        face = Steps.read(json, "face");
        sword = Steps.read(json, "sword");
        hood = Steps.read(json, "hood");
        for (Map.Entry<String, JsonElement> bone : json.getAsJsonObject("bones").entrySet()) {
            for (Map.Entry<String, JsonElement> channel : bone.getValue().getAsJsonObject().entrySet()) {
                int kind = switch (channel.getKey()) {
                    case "rot" -> ROTATION;
                    case "pos" -> POSITION;
                    default -> SCALE;
                };
                tracks.add(new Track(bone.getKey(), kind, channel.getValue().getAsJsonArray()));
            }
        }
    }

    public interface Output {
        void set(String bone, int channel, float x, float y, float z);
    }

    public void sample(float time, Output out) {
        float t = wrap(time);
        for (Track track : tracks) {
            track.sample(t, out);
        }
    }

    public String face(float time) {
        return face == null ? "neutral" : face.at(wrap(time));
    }

    @Nullable
    public String sword(float time) {
        return sword == null ? null : sword.at(wrap(time));
    }

    @Nullable
    public String hood(float time) {
        return hood == null ? null : hood.at(wrap(time));
    }

    private float wrap(float time) {
        return loop ? time % length : Math.min(time, length);
    }

    private record Steps(float[] times, String[] values) {
        @Nullable
        static Steps read(JsonObject json, String name) {
            if (!json.has(name)) {
                return null;
            }
            JsonArray keys = json.getAsJsonArray(name);
            Steps steps = new Steps(new float[keys.size()], new String[keys.size()]);
            for (int i = 0; i < keys.size(); i++) {
                steps.times[i] = keys.get(i).getAsJsonArray().get(0).getAsFloat();
                steps.values[i] = keys.get(i).getAsJsonArray().get(1).getAsString();
            }
            return steps;
        }

        String at(float t) {
            int i = times.length - 1;
            while (i > 0 && t < times[i]) {
                i--;
            }
            return values[i];
        }
    }

    private static final class Track {
        private final String bone;
        private final int channel;
        private final float[] times;
        private final float[][] values;
        private final String[] eases;

        Track(String bone, int channel, JsonArray keys) {
            this.bone = bone;
            this.channel = channel;
            times = new float[keys.size()];
            values = new float[keys.size()][];
            eases = new String[keys.size()];
            for (int i = 0; i < times.length; i++) {
                JsonArray k = keys.get(i).getAsJsonArray();
                times[i] = k.get(0).getAsFloat();
                values[i] = new float[]{k.get(1).getAsFloat(), k.get(2).getAsFloat(), k.get(3).getAsFloat()};
                eases[i] = k.get(4).getAsString().intern();
            }
        }

        void sample(float t, Output out) {
            int next = 0;
            while (next < times.length && times[next] <= t) {
                next++;
            }
            if (next == 0 || next == times.length) {
                float[] v = values[next == 0 ? 0 : next - 1];
                out.set(bone, channel, v[0], v[1], v[2]);
                return;
            }
            float[] a = values[next - 1], b = values[next];
            float k = ease((t - times[next - 1]) / (times[next] - times[next - 1]), eases[next]);
            out.set(bone, channel, a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k);
        }
    }

    private static float ease(float k, String kind) {
        float r = 1 - k;
        return switch (kind) {
            case "l" -> k;
            case "in" -> k * k * k;
            case "out" -> 1 - r * r * r;
            case "back" -> 1 - 2.70158F * r * r * r + 1.70158F * r * r;
            case "hold" -> 0;
            default -> k * k * (3 - 2 * k);
        };
    }
}
