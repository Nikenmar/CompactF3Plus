package net.nikenmar.compactf3plus.hud;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.nikenmar.compactf3plus.config.HudOptions;

import java.util.Map;

/** What the crosshair points at: crop growth, block, fluid and entity. */
final class TargetLines {

    static void all(HudFrame f) {
        // Crop growth and the targeted-block line share one crosshair pick.
        BlockState target = null;
        if ((HudOptions.showCropGrowth.get() || HudOptions.showTargetBlock.get())
                && f.mc.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
            target = f.level.getBlockState(hit.getBlockPos());
        }
        if (target != null) {
            cropGrowth(f, target);
            block(f, target);
        }
        fluid(f);
        entity(f);
    }

    // Any block with an integer "age" property: vanilla crops, stems, berries and the
    // modded ones that follow the same convention.
    private static void cropGrowth(HudFrame f, BlockState state) {
        if (!HudOptions.showCropGrowth.get())
            return;
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && age.getName().equals("age")) {
                int value = state.getValue(age);
                int max = 0;
                for (int possible : age.getPossibleValues())
                    max = Math.max(max, possible);
                int percent = max == 0 ? 100 : value * 100 / max;
                f.lines.add("Crop Age: " + value + "/" + max + " (" + percent + "%)");
                return;
            }
        }
    }

    // Registry id, so modded blocks resolve too.
    private static void block(HudFrame f, BlockState state) {
        if (!HudOptions.showTargetBlock.get())
            return;
        HudLines.Line line = f.lines.next().add("Block: " + BuiltInRegistries.BLOCK.getKey(state.getBlock()));
        if (HudOptions.showTargetProperties.get() && !state.getValues().isEmpty()) {
            StringBuilder props = new StringBuilder(" [");
            boolean first = true;
            for (Map.Entry<Property<?>, Comparable<?>> entry : state.getValues().entrySet()) {
                if (!first)
                    props.append(", ");
                first = false;
                props.append(entry.getKey().getName()).append('=').append(valueName(entry.getKey(), entry.getValue()));
            }
            line.add(props.append(']').toString(), HudLines.GREY);
        }
    }

    // Needs its OWN pick: mc.hitResult clips with ClipContext.Fluid.NONE and passes
    // straight through water, so reusing it would leave this line permanently empty.
    private static void fluid(HudFrame f) {
        if (!HudOptions.showTargetFluid.get())
            return;
        HitResult hit = f.player.pick(f.player.blockInteractionRange(), f.partialTick, true);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            FluidState fluid = f.level.getFluidState(blockHit.getBlockPos());
            if (!fluid.isEmpty())
                f.lines.add("Fluid: " + BuiltInRegistries.FLUID.getKey(fluid.getType()));
        }
    }

    private static void entity(HudFrame f) {
        if (HudOptions.showTargetEntity.get() && f.mc.crosshairPickEntity != null)
            f.lines.add("Entity: " + BuiltInRegistries.ENTITY_TYPE.getKey(f.mc.crosshairPickEntity.getType()));
    }

    // Renders "name=value" for any property without knowing its value type.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static String valueName(Property<?> property, Comparable<?> value) {
        return ((Property) property).getName((Comparable) value);
    }

    private TargetLines() {
    }
}
