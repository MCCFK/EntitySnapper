package mccfk.entitysnapper.java.capture;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import mccfk.entitysnapper.java.bio_container.BioContainerStorage;

public final class EntityGrantService {

    public enum GrantStyle {
        SINGLE_BOXES,
        NESTED_ONE_BOX
    }

    private static final int MAX_SLOTS = EntityCatalog.SLOTS_PER_SHULKER_BOX;

    private EntityGrantService() {
    }

    public static int grant(ServerPlayer player, CapturedEntity.CaptureSettings settings, GrantStyle style) {
        List<ItemStack> boxes = buildBoxes(settings);
        if (boxes.isEmpty()) {
            return 0;
        }
        if (style == GrantStyle.NESTED_ONE_BOX) {
            give(player, nest(boxes));
            return 1;
        }
        for (ItemStack box : boxes) {
            give(player, box);
        }
        return boxes.size();
    }

    public static List<ItemStack> buildBoxes(CapturedEntity.CaptureSettings settings) {
        List<ItemStack> boxes = new ArrayList<>();
        for (Map.Entry<EntityCatalog.Category, List<EntityCatalog.Entry>> mapEntry : EntityCatalog.catalog().entrySet()) {
            List<ItemStack> containers = new ArrayList<>();
            for (EntityCatalog.Entry entry : mapEntry.getValue()) {
                if (entry.category() != mapEntry.getKey()) {
                    continue;
                }
                containers.add(containerStack(entry, settings));
            }
            boxes.addAll(packBoxes(containers, mapEntry.getKey()));
        }
        return boxes;
    }

    private static ItemStack containerStack(EntityCatalog.Entry entry, CapturedEntity.CaptureSettings settings) {
        CapturedEntity captured;
        if (entry.type() == EntityType.PLAYER) {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("PlayerUUID", UUID.randomUUID());
            captured = new CapturedEntity("minecraft:player", tag, true, settings);
        } else {
            CompoundTag data = new CompoundTag();
            data.putString("id", entry.id().toString());
            captured = new CapturedEntity(entry.id().toString(), data, false, settings);
        }
        ItemStack stack = BioContainerStorage.of(captured);
        stack.setCount(EntityCatalog.STACK_PER_ENTITY);
        return stack;
    }

    private static List<ItemStack> packBoxes(List<ItemStack> containers, EntityCatalog.Category category) {
        List<ItemStack> boxes = new ArrayList<>();
        NonNullList<ItemStack> slots = NonNullList.withSize(EntityCatalog.SLOTS_PER_SHULKER_BOX, ItemStack.EMPTY);
        int index = 0;
        for (ItemStack container : containers) {
            if (index >= MAX_SLOTS) {
                boxes.add(boxFrom(slots, category, false));
                slots = NonNullList.withSize(EntityCatalog.SLOTS_PER_SHULKER_BOX, ItemStack.EMPTY);
                index = 0;
            }
            slots.set(index, container);
            index++;
        }
        if (index > 0) {
            boxes.add(boxFrom(slots, category, false));
        } else if (boxes.isEmpty()) {
            boxes.add(boxFrom(slots, category, false));
        }
        return boxes;
    }

    private static ItemStack boxFrom(NonNullList<ItemStack> slots, EntityCatalog.Category category, boolean nested) {
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        NonNullList<ItemStack> padded = NonNullList.withSize(EntityCatalog.SLOTS_PER_SHULKER_BOX, ItemStack.EMPTY);
        for (int i = 0; i < slots.size(); i++) {
            padded.set(i, slots.get(i));
        }
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(padded));
        String key = nested ? "entitysnapper.snapper.box.nested" : boxNameKey(category);
        box.set(DataComponents.CUSTOM_NAME, Component.translatable(key).withStyle(ChatFormatting.GOLD));
        return box;
    }

    private static String boxNameKey(EntityCatalog.Category category) {
        return switch (category) {
            case FRIENDLY -> "entitysnapper.snapper.box.friendly";
            case NEUTRAL -> "entitysnapper.snapper.box.neutral";
            case HOSTILE -> "entitysnapper.snapper.box.hostile";
            case TECHNICAL -> "entitysnapper.snapper.box.technical";
        };
    }

    private static ItemStack nest(List<ItemStack> boxes) {
        List<ItemStack> layer = boxes;
        while (layer.size() > 1) {
            List<ItemStack> nextLayer = new ArrayList<>();
            for (int i = 0; i < layer.size(); i += MAX_SLOTS) {
                List<ItemStack> chunk = layer.subList(i, Math.min(layer.size(), i + MAX_SLOTS));
                NonNullList<ItemStack> slots = NonNullList.withSize(EntityCatalog.SLOTS_PER_SHULKER_BOX, ItemStack.EMPTY);
                for (int s = 0; s < chunk.size(); s++) {
                    slots.set(s, chunk.get(s));
                }
                nextLayer.add(boxFrom(slots, null, true));
            }
            layer = nextLayer;
        }
        return layer.get(0);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}