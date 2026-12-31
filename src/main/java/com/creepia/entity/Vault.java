package com.creepia.entity;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.ref.Reference;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;

final class Vault {
    private static final int MOST = 600, OBJECTS = 1500, DEPTH = 7;
    private static final int TABLE = 4096;

    private record Slot(DoubleSupplier get, DoubleConsumer set) {
    }

    private static final Map<LivingEntity, List<Slot>> KNOWN = new WeakHashMap<>();

    private Vault() {
    }

    static boolean write(LivingEntity mob, float before, float goal) {
        mob.setHealth(mob.getHealth());
        if (!find(mob, before, goal)) {
            return false;
        }
        mob.setHealth(mob.getHealth());
        return true;
    }

    private static boolean find(LivingEntity mob, float before, float goal) {
        List<Slot> known = KNOWN.get(mob);
        if (known != null) {
            if (together(mob, known, goal)) {
                return true;
            }
            KNOWN.remove(mob);
        }
        Search search = new Search(mob);
        float now = mob.getHealth();
        List<Slot> copies = search.entries.stream().filter(s -> (float) s.get.getAsDouble() == now).toList();
        if (!copies.isEmpty() && together(mob, copies, goal)) {
            KNOWN.put(mob, copies);
            return true;
        }
        double max = mob.getMaxHealth();
        List<Slot> all = new ArrayList<>(search.entries);
        all.addAll(search.slots);
        for (Slot slot : all) {
            double old = slot.get.getAsDouble();
            for (double value : new double[]{goal, old + (before - goal), old - (before - goal), goal / max}) {
                if (value == old || !Double.isFinite(value)) {
                    continue;
                }
                if (attempt(mob, slot, value, goal)) {
                    if (value == goal) {
                        KNOWN.put(mob, List.of(slot));
                    }
                    return true;
                }
                putBack(slot, old);
            }
        }
        return false;
    }

    private static void putBack(Slot slot, double old) {
        try {
            slot.set.accept(old);
        } catch (RuntimeException e) {
            LogUtils.getLogger().debug("Creepia could not put a number back", e);
        }
    }

    private static boolean together(LivingEntity mob, List<Slot> slots, float goal) {
        double[] old = slots.stream().mapToDouble(s -> s.get.getAsDouble()).toArray();
        try {
            slots.forEach(s -> s.set.accept(goal));
            if (isRight(mob, goal)) {
                return true;
            }
        } catch (RuntimeException e) {
            LogUtils.getLogger().debug("Creepia could not change a number", e);
        }
        for (int i = 0; i < old.length; i++) {
            putBack(slots.get(i), old[i]);
        }
        return false;
    }

    private static boolean attempt(LivingEntity mob, Slot slot, double value, float goal) {
        try {
            slot.set.accept(value);
            return isRight(mob, goal);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean isRight(LivingEntity mob, float goal) {
        float now = mob.getHealth();
        return now <= goal + Wounds.tolerance(goal) && now >= goal - 1 - Wounds.tolerance(goal);
    }

    static void writeRaw(LivingEntity mob, float health) {
        SynchedEntityData data = mob.getEntityData();
        SynchedEntityData.DataItem<?> item = data.itemsById.get(LivingEntity.DATA_HEALTH_ID.getId());
        if (item != null) {
            put(data, item, health);
        }
    }

    @SuppressWarnings("unchecked")
    private static void put(SynchedEntityData data, SynchedEntityData.DataItem<?> item, Object value) {
        ((SynchedEntityData.DataItem<Object>) item).setValue(value);
        item.setDirty(true);
        data.isDirty = true;
    }

    private static Object like(Class<?> type, double value) {
        return type == Float.class ? (Object) (float) value : type == Double.class ? (Object) value : type == Integer.class ? (Object) (int) Math.round(value)
                : type == Long.class ? (Object) Math.round(value) : (Object) (short) Math.round(value);
    }

    private static boolean isNumber(@Nullable Object value) {
        return value instanceof Float || value instanceof Double || value instanceof Integer || value instanceof Long;
    }

    private static final class Search {
        final List<Slot> entries = new ArrayList<>(), slots = new ArrayList<>();
        private final LivingEntity mob;
        private final Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Deque<Object> queue = new ArrayDeque<>();
        private final Deque<Integer> depths = new ArrayDeque<>();

        Search(LivingEntity mob) {
            this.mob = mob;
            synched();
            nbt(mob.getPersistentData(), 0);
            visit(mob, 0);
            while (!queue.isEmpty() && seen.size() < OBJECTS && slots.size() < MOST) {
                Object owner = queue.poll();
                int depth = depths.poll();
                try {
                    look(owner, depth);
                } catch (RuntimeException | LinkageError e) {
                    LogUtils.getLogger().debug("Creepia could not look into {}", owner.getClass(), e);
                }
            }
        }

        private void visit(@Nullable Object value, int depth) {
            if (value == null || depth > DEPTH || value != mob && (value instanceof Entity || value instanceof Level) || value instanceof Enum || value instanceof Class
                    || value instanceof ClassLoader || value instanceof Thread || !(value instanceof Map || value instanceof Collection || value instanceof Reference || isForeign(value.getClass()))) {
                return;
            }
            if (seen.add(value)) {
                queue.add(value);
                depths.add(depth);
            }
        }

        private void look(Object owner, int depth) {
            if (owner instanceof Map<?, ?> table) {
                table(table, depth);
            } else if (owner instanceof Collection<?> many) {
                if (many.size() <= 64) {
                    many.forEach(o -> visit(o, depth + 1));
                }
                return;
            } else if (owner instanceof Reference<?> reference) {
                visit(reference.get(), depth);
                return;
            }
            for (Class<?> type = owner.getClass(); type != null && isForeign(type); type = type.getSuperclass()) {
                for (Field field : Depths.fields(type)) {
                    field(owner, field, depth);
                }
            }
        }

        @SuppressWarnings("unchecked")
        private void table(Map<?, ?> table, int depth) {
            if (table.size() > TABLE) {
                return;
            }
            for (Map.Entry<?, ?> entry : table.entrySet()) {
                Object name = entry.getKey(), value = entry.getValue(), key = name instanceof Reference<?> reference ? reference.get() : name;
                boolean own = key == mob || mob.getUUID().equals(key) || key instanceof Integer id && id == mob.getId();
                if (own && isNumber(value)) {
                    entries.add(new Slot(() -> table.get(name) instanceof Number n ? n.doubleValue() : 0, v -> enter((Map<Object, Object>) table, name, like(value.getClass(), v))));
                } else if (own || table.size() <= 32) {
                    visit(value, own ? Math.min(depth, 2) : depth + 1);
                }
            }
        }

        private static void enter(Map<Object, Object> table, Object name, Object value) {
            for (Map.Entry<Object, Object> line : table.entrySet()) {
                if (line.getKey() == name) {
                    try {
                        line.setValue(value);
                    } catch (UnsupportedOperationException e) {
                        break;
                    }
                    return;
                }
            }
            table.put(name, value);
        }

        private void field(Object owner, Field field, int depth) {
            boolean shared = Modifier.isStatic(field.getModifiers());
            if (field.getType().isPrimitive() && shared) {
                return;
            }
            Object value = Depths.read(field, owner);
            if (isNumber(value)) {
                if (!shared && !Modifier.isFinal(field.getModifiers())) {
                    slots.add(new Slot(() -> Depths.read(field, owner) instanceof Number n ? n.doubleValue() : 0, v -> Depths.write(field, owner, like(value.getClass(), v))));
                }
            } else if (value instanceof AtomicInteger number) {
                slots.add(new Slot(number::get, v -> number.set((int) Math.round(v))));
            } else if (value instanceof AtomicLong number) {
                slots.add(new Slot(number::get, v -> number.set(Math.round(v))));
            } else if (value instanceof float[] numbers && numbers.length <= 16) {
                for (int i = 0; i < numbers.length; i++) {
                    int k = i;
                    slots.add(new Slot(() -> numbers[k], v -> numbers[k] = (float) v));
                }
            } else if (value instanceof double[] numbers && numbers.length <= 16) {
                for (int i = 0; i < numbers.length; i++) {
                    int k = i;
                    slots.add(new Slot(() -> numbers[k], v -> numbers[k] = v));
                }
            } else if (value instanceof CompoundTag tag) {
                nbt(tag, 0);
            } else {
                visit(value, depth + 1);
            }
        }

        private void synched() {
            SynchedEntityData data = mob.getEntityData();
            for (SynchedEntityData.DataItem<?> item : data.itemsById.values()) {
                EntityDataAccessor<?> accessor = item.getAccessor();
                if (isNumber(item.getValue()) && !accessor.equals(LivingEntity.DATA_HEALTH_ID)) {
                    Class<?> type = item.getValue().getClass();
                    slots.add(new Slot(() -> ((Number) item.getValue()).doubleValue(), v -> put(data, item, like(type, v))));
                }
            }
        }

        private void nbt(CompoundTag tag, int depth) {
            for (String key : List.copyOf(tag.getAllKeys())) {
                Tag value = tag.get(key);
                if (value instanceof CompoundTag inner && depth < 3) {
                    nbt(inner, depth + 1);
                } else if (value instanceof FloatTag || value instanceof DoubleTag || value instanceof IntTag || value instanceof LongTag) {
                    slots.add(new Slot(() -> tag.get(key) instanceof NumericTag n ? n.getAsDouble() : 0, v -> tag.put(key, value instanceof FloatTag ? FloatTag.valueOf((float) v)
                            : value instanceof DoubleTag ? DoubleTag.valueOf(v) : value instanceof IntTag ? IntTag.valueOf((int) Math.round(v)) : LongTag.valueOf(Math.round(v)))));
                }
            }
        }
    }

    private static boolean isForeign(Class<?> type) {
        String name = type.getName();
        return !type.isArray() && !name.startsWith("net.minecraft.") && !name.startsWith("net.minecraftforge.") && !name.startsWith("java.") && !name.startsWith("javax.")
                && !name.startsWith("jdk.") && !name.startsWith("sun.") && !name.startsWith("com.mojang.") && !name.startsWith("it.unimi.") && !name.startsWith("com.google.")
                && !name.startsWith("org.") && !name.startsWith("io.netty.") && !name.startsWith("cpw.");
    }

    private static final class Depths {
        private static final Map<Class<?>, Field[]> FIELDS = new HashMap<>();
        @Nullable
        private static final MethodHandles.Lookup TRUSTED = trusted();
        @Nullable
        private static final MethodHandle DECLARED = declared();

        @Nullable
        private static MethodHandles.Lookup trusted() {
            try {
                Field unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                unsafe.setAccessible(true);
                sun.misc.Unsafe memory = (sun.misc.Unsafe) unsafe.get(null);
                Field lookup = MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
                return (MethodHandles.Lookup) memory.getObject(memory.staticFieldBase(lookup), memory.staticFieldOffset(lookup));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                return null;
            }
        }

        @Nullable
        private static MethodHandle declared() {
            try {
                return TRUSTED == null ? null : TRUSTED.findVirtual(Class.class, "getDeclaredFields0", MethodType.methodType(Field[].class, boolean.class));
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }

        static Field[] fields(Class<?> type) {
            return FIELDS.computeIfAbsent(type, t -> {
                try {
                    if (DECLARED != null) {
                        return (Field[]) DECLARED.invokeExact(t, false);
                    }
                } catch (Throwable e) {
                    LogUtils.getLogger().debug("Creepia has to do without the hidden fields of {}", t, e);
                }
                return t.getDeclaredFields();
            });
        }

        @Nullable
        static Object read(Field field, Object owner) {
            boolean shared = Modifier.isStatic(field.getModifiers());
            try {
                if (TRUSTED != null) {
                    MethodHandle getter = TRUSTED.unreflectGetter(field);
                    return shared ? getter.invoke() : getter.invoke(owner);
                }
                field.setAccessible(true);
                return field.get(owner);
            } catch (Throwable e) {
                return null;
            }
        }

        static void write(Field field, Object owner, Object value) {
            try {
                if (TRUSTED != null && !Modifier.isFinal(field.getModifiers())) {
                    TRUSTED.unreflectSetter(field).invoke(owner, value);
                } else {
                    field.setAccessible(true);
                    field.set(owner, value);
                }
            } catch (Throwable e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
