package com.ghostipedia.cosmiccore.common.machine.multiblock.electric;

import com.ghostipedia.cosmiccore.api.machine.multiblock.MagnetWorkableElectricMultiblockMachine;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.IEnergyContainer;
import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

public class MagneticFieldMachine extends MagnetWorkableElectricMultiblockMachine implements ITieredMachine {

    @Getter
    private int fieldChargeRate;
    @Getter
    @SaveField
    private int fieldStrength = 0;
    @Nullable
    protected EnergyContainerList inputEnergyContainers;
    @Nullable
    protected TickableSubscription preMagnetSubs;

    public MagneticFieldMachine(BlockEntityCreationInfo holder) {
        super(holder);
    }

    @Override
    public void formStructure(@org.jetbrains.annotations.NotNull String substructureName) {
        super.formStructure(substructureName);

        List<IEnergyContainer> inputEnergyContainers = new ArrayList<>();
        for (MultiblockPartMachine part : getParts()) {
            var handlers = part.getRecipeHandlers();
            for (var handler : handlers) {
                IO handlerIO = handler.getHandlerIO();
                if (handlerIO == IO.IN) {
                    var containers = handler.getCapability(EURecipeCapability.CAP).stream()
                            .filter(IEnergyContainer.class::isInstance)
                            .map(IEnergyContainer.class::cast)
                            .toList();
                    inputEnergyContainers.addAll(containers);
                    traitSubscriptions.add(handler.subscribe(this::updateMagnetFieldSubscription));

                }
            }
        }
        this.inputEnergyContainers = new EnergyContainerList(inputEnergyContainers);
        updateMagnetFieldSubscription();
    }

    protected void updateMagnetFieldSubscription() {
        if (fieldStrength > 0 || (inputEnergyContainers != null && inputEnergyContainers.getEnergyStored() > 0)) {
            preMagnetSubs = subscribeServerTick(preMagnetSubs, this::updateFieldStrength);
        } else if (preMagnetSubs != null) {
            preMagnetSubs.unsubscribe();
            preMagnetSubs = null;
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote() && isFormed()) {
            updateMagnetFieldSubscription();
        }
    }

    @Override
    public void invalidateStructure(String substructureName) {
        super.invalidateStructure(substructureName);
        this.inputEnergyContainers = null;
        setFieldStrength(0);
        updateMagnetFieldSubscription();
    }

    public void updateFieldStrength() {
        if (!isWorkingEnabled() || inputEnergyContainers == null) {
            return;
        }
        if (inputEnergyContainers.getEnergyStored() > getEnergyCost() && getMagnetStrength() > fieldStrength) {
            if (fieldStrength < 0) {
                setFieldStrength(0);
            }
            if (fieldStrength > getMagnetStrength()) {
                setFieldStrength(getMagnetStrength());
            }
            inputEnergyContainers.removeEnergy(getEnergyCost());
            setFieldStrength(fieldStrength + getMagnetRegen());
            setFieldStrength(Math.min(fieldStrength, getMagnetStrength()));

        }
    }

    @Override
    public boolean beforeWorking(@org.jetbrains.annotations.Nullable GTRecipe recipe) {
        if (recipe.data.getInt("min_field") <= fieldStrength) {
            if (recipe.data.contains("decay_rate") && recipe.data.getInt("decay_rate") > 0) {
                if (!recipe.data.getBoolean("per_tick")) {
                    setFieldStrength(fieldStrength - recipe.data.getInt("decay_rate"));
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onWorking() {
        GTRecipe recipe = recipeLogic.getLastRecipe();
        if (!recipe.data.getBoolean("per_tick")) {
            return super.onWorking();
        }
        if (!recipe.data.contains("decay_rate") || recipe.data.getInt("decay_rate") <= 0) {
            return false;
        }
        if (fieldStrength < recipe.data.getInt("min_field")) {
            return false;
        }
        setFieldStrength(fieldStrength - recipe.data.getInt("decay_rate"));
        return super.onWorking();
    }

    private void setFieldStrength(int fieldStrength) {
        if (this.fieldStrength == fieldStrength) return;
        this.fieldStrength = fieldStrength;
        markAsChanged();
    }

    public void addDisplayText(List<Component> textList) {
        if (isFormed) {
            textList.add(Component.translatable("cosmiccore.multiblock.current_field_strength", fieldStrength));
            textList.add(Component.translatable("cosmiccore.multiblock.magnetic_field_strength",
                    Component.translatable(FormattingUtil.formatNumbers(this.getMagnetType().getMagnetFieldCapacity()))
                            .setStyle(Style.EMPTY.withColor(ChatFormatting.GOLD))));
            textList.add(Component.translatable("cosmiccore.multiblock.magnetic_regen",
                    Component.translatable(FormattingUtil.formatNumbers(this.getMagnetType().getMagnetRegenRate()))
                            .setStyle(Style.EMPTY.withColor(ChatFormatting.GOLD))));
        }
    }
}
