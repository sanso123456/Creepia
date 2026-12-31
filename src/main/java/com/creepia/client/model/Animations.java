package com.creepia.client.model;

import com.creepia.Creepia;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.HashMap;
import java.util.Map;

public final class Animations extends SimpleJsonResourceReloadListener {
    private static final Map<String, Animation> ALL = new HashMap<>();

    public Animations() {
        super(new Gson(), "creepia_animations");
    }

    static Animation get(String name) {
        return ALL.get(name);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        ALL.clear();
        files.forEach((id, json) -> {
            if (id.getNamespace().equals(Creepia.MODID)) {
                ALL.put(id.getPath(), new Animation(json.getAsJsonObject()));
            }
        });
    }
}
