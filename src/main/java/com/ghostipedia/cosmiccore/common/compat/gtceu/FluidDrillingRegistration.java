package com.ghostipedia.cosmiccore.common.compat.gtceu;

import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.multiblock.pattern.MultiblockPatternBuilder;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.gregtechceu.gtceu.common.machine.multiblock.electric.FluidDrillMachine;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import static com.gregtechceu.gtceu.api.multiblock.Predicates.*;
import static com.gregtechceu.gtceu.api.multiblock.util.RelativeDirection.*;

public final class FluidDrillingRegistration {

    private FluidDrillingRegistration() {}

    public static void init() {
        for (var definition : GTMultiMachines.FLUID_DRILLING_RIG) {
            if (definition == null) continue;
            MachineDefinitionOverrides.editMultiblock(definition, properties -> {
                int tier = properties.tier();
                var tooltip = properties.tooltip();
                tooltip.getTooltipEntries().values()
                        .forEach(entries -> entries.removeIf(entry -> entry.component().left()
                                .filter(line -> line.getContents() instanceof TranslatableContents text &&
                                        text.getKey().equals("machine.gtceu.fluid_drilling_rig.depletion"))
                                .isPresent()));
                tooltip.tooltip(Component.translatable("cosmiccore.fluid_drill.area.tooltip", 2 * (tier - 1) + 1));
                tooltip.tooltip(Component.translatable("cosmiccore.fluid_drill.hatches"));
                properties.patterns().put("main", machine -> MultiblockPatternBuilder.start(FRONT, UP, RIGHT)
                        .slice("XXX", "#F#", "#F#", "#F#", "###", "###", "###")
                        .slice("XXX", "FCF", "FCF", "FCF", "#F#", "#F#", "#F#")
                        .slice("XSX", "#F#", "#F#", "#F#", "###", "###", "###")
                        .where('S', controller(blocks(machine.getBlock())))
                        .where('X', blocks(FluidDrillMachine.getCasingState(tier)).setMinGlobalLimited(3)
                                .and(abilities(PartAbility.INPUT_ENERGY).setMinGlobalLimited(1).setMaxGlobalLimited(2))
                                .and(abilities(PartAbility.EXPORT_FLUIDS, PartAbility.EXPORT_FLUIDS_4X)
                                        .setMinGlobalLimited(1)))
                        .where('C', blocks(FluidDrillMachine.getCasingState(tier)))
                        .where('F', frames(FluidDrillMachine.getFrameMaterial(tier)))
                        .where('#', any()).build());
            });
        }
    }
}
