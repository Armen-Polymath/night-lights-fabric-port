package com.flechazo.nightlights.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class MultiplayerTest {
    private MultiplayerTest() {}

    static void run(ClientGameTestContext context) {
        String address = "127.0.0.1:" + Integer.getInteger("nightlights.test.port");
        context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client,
                ServerAddress.parseString(address), new ServerData("fixture", address, ServerData.Type.OTHER), false, null));
        BlockPos lamp = new BlockPos(0, 100, 0);
        var wearable = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("nightlights", "frog_red"));
        context.waitFor(c -> c.level != null && c.player != null
                && c.level.players().size() == 2 && c.level.getBlockState(lamp).getLightEmission() == 8
                && c.level.players().stream().anyMatch(p -> p.getItemBySlot(EquipmentSlot.HEAD).is(wearable)), 6000);
        System.out.println("NL_MULTIPLAYER_READY");
        if (Boolean.getBoolean("nightlights.test.actor")) {
            // The driver sends a stick to the actor's offhand once both clients see the initial scene.
            context.waitFor(c -> !c.player.getOffhandItem().isEmpty(), 6000);
            context.runOnClient(c -> c.gameMode.useItemOn(c.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(lamp), Direction.UP, lamp, false)));
        }
        context.waitFor(c -> c.level.getBlockState(lamp).getLightEmission() == 13
                && c.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, lamp.east()) == 12, 6000);
        context.waitFor(c -> c.gui.screen() == null, 6000);
        context.runOnClient(c -> { if (!c.gui.hud.isHidden()) c.gui.hud.toggle(); });
        context.waitTicks(12);
        context.takeScreenshot("multiplayer");
        System.out.println("NL_MULTIPLAYER_VERIFIED");
        context.waitFor(c -> c.player.getInventory().contains(
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)), 6000);
        context.runOnClient(client -> {
            client.level.disconnect(net.minecraft.network.chat.Component.literal("Test finished"));
            client.disconnectWithSavingScreen();
        });
        context.waitFor(c -> c.level == null);
        context.waitTicks(2);
        context.setScreen(TitleScreen::new);
    }
}
