package com.refinedmods.refinedstorage.item.blockitem;

import com.refinedmods.refinedstorage.block.BaseBlock;
import com.refinedmods.refinedstorage.render.Styles;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.refinedmods.refinedstorage.energy.EnergyItems;
import team.reborn.energy.api.EnergyStorage;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

public abstract class EnergyBlockItem extends BaseBlockItem {
    private final Supplier<Integer> energyCapacity;
    private final boolean creative;

    protected EnergyBlockItem(BaseBlock block, Item.Properties properties, boolean creative, Supplier<Integer> energyCapacity) {
        super(block, properties);

        this.creative = creative;
        this.energyCapacity = energyCapacity;
    }

    public int getEnergyCapacity() { return energyCapacity.get(); }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !creative;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        EnergyStorage energy = EnergyItems.view(stack);
        if (energy == EnergyStorage.EMPTY) {
            return 0;
        }
        float stored = (float) energy.getAmount() / (float) energy.getCapacity();
        return Math.round(stored * 13F);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        EnergyStorage energy = EnergyItems.view(stack);
        if (energy == EnergyStorage.EMPTY) {
            return super.getBarColor(stack);
        }
        return Mth.hsvToRgb(Math.max(0.0F, (float) energy.getAmount() / (float) energy.getCapacity()) / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);

        if (!creative) {
            EnergyStorage energy = EnergyItems.view(stack);
            tooltip.add(Component.translatable("misc.refinedstorage.energy_stored", energy.getAmount(), energy.getCapacity()).setStyle(Styles.GRAY));
        }
    }
}


