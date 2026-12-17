package com.flechazo.nightlights.test;

import com.flechazo.nightlights.block.AbstractLightBlock;
import com.flechazo.nightlights.block.CeilingLightBlock;
import com.flechazo.nightlights.init.ModCreativeTab;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import com.flechazo.nightlights.block.AbstractNightLightBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class ParityTest implements FabricClientGameTest {
    private static final BlockPos SWITCH = new BlockPos(0, 3, 0);

    private static void check(boolean pass, Object detail) {
        if (!pass) throw new AssertionError(detail);
    }

    private static List<Identifier> lights() {
        return BuiltInRegistries.BLOCK.keySet().stream()
                .filter(id -> id.getNamespace().equals("nightlights")).sorted().toList();
    }

    @Override public void runTest(ClientGameTestContext context) {
        if (System.getProperty("nightlights.test.port") != null) {
            MultiplayerTest.run(context);
            return;
        }
        try (var world = context.worldBuilder().create()) {
            world.getServer().runCommand("tp @a 0.5 4 5.5 180 12");
            world.getServer().runOnServer(server -> {
                check(lights().size() == 82, "block registry");
                verifyRecipes(server);
                verifyBlocks(server);
                var level = server.overworld();
                level.setBlockAndUpdate(SWITCH.below(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(SWITCH, block("frog_red").defaultBlockState());
            });
            context.waitFor(client -> client.level.getBrightness(LightLayer.BLOCK, SWITCH.east()) == 7);
            context.waitTicks(10);
            var sounds = new java.util.concurrent.ConcurrentLinkedQueue<net.minecraft.client.resources.sounds.SoundInstance>();
            net.minecraft.client.sounds.SoundEventListener listener = (sound, event, range) -> {
                if (sound.getIdentifier().getPath().startsWith("block.stone_button.click_")) sounds.add(sound);
            };
            context.runOnClient(c -> c.getSoundManager().addListener(listener));
            for (int emission : new int[]{13, 0, 8}) {
                world.getServer().runOnServer(server -> interact(server.getPlayerList().getPlayers().getFirst(), SWITCH));
                context.waitFor(client -> client.level.getBlockState(SWITCH).getLightEmission() == emission
                        && client.level.getBrightness(LightLayer.BLOCK, SWITCH.east()) == Math.max(0, emission - 1)
                        && !sounds.isEmpty());
                var sound = sounds.remove();
                // Vanilla random/click scales the event volume by 0.3 and the pitch by 0.5 or 0.6.
                float expectedPitch = (0.5F + emission * 0.03F) * (emission == 0 ? 0.5F : 0.6F);
                check(sound.getIdentifier().getPath().equals("block.stone_button.click_" + (emission == 0 ? "off" : "on"))
                        && Math.abs(sound.getVolume() - 0.18F) < 0.001F
                        && Math.abs(sound.getPitch() - expectedPitch) < 0.001F, sound.getIdentifier());
            }
            context.runOnClient(c -> c.getSoundManager().removeListener(listener));
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(block("octopus_lime")));
            });
            context.waitFor(client -> client.player.getItemBySlot(EquipmentSlot.HEAD).is(block("octopus_lime").asItem()));
            context.runOnClient(ParityTest::verifyModels);
            var reload = context.computeOnClient(Minecraft::reloadResourcePacks);
            context.waitFor(client -> reload.isDone());
            reload.join();
            context.runOnClient(ParityTest::verifyModels);
            captureFamilies(context, world);
        }
    }

    private static void captureFamilies(ClientGameTestContext context,
                                       net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world) {
        world.getServer().runCommand("kill @e[type=item]");
        world.getServer().runCommand("time set noon");
        world.getServer().runCommand("gamemode spectator @a");
        context.runOnClient(client -> { if (!client.gui.hud.isHidden()) client.gui.hud.toggle(); });
        int row = 0;
        for (String family : List.of("frog", "mushroom", "octopus", "fairy_lights", "hanging_lights")) {
            int x = 20 * ++row;
            boolean ceiling = family.endsWith("lights");
            var ids = lights().stream().filter(id -> id.getPath().startsWith(family + "_")).toList();
            world.getServer().runCommand("forceload add " + (x - 4) + " 0 " + (x + 4) + " 0");
            world.getServer().runOnServer(server -> {
                var level = server.overworld();
                for (int i = 0; i < ids.size(); i++) {
                    var pos = new BlockPos(x - 4 + i % 9, 6 + 2 * (i / 9), 0);
                    level.setBlockAndUpdate(ceiling ? pos.above() : pos.below(), Blocks.SMOOTH_STONE.defaultBlockState());
                    var b = BuiltInRegistries.BLOCK.getValue(ids.get(i));
                    level.setBlockAndUpdate(pos, b.defaultBlockState().setValue(
                            ceiling ? CeilingLightBlock.FACING : AbstractNightLightBlock.FACING, Direction.SOUTH));
                }
            });
            world.getServer().runCommand("tp @a " + (x + 0.5) + " " + (ceiling ? "5.0" : "8.0") + " 6.5 180 " + (ceiling ? "-9" : "18"));
            context.waitFor(c -> c.player.blockPosition().getX() == x);
            world.getConnection().waitForChunksRender();
            context.waitTicks(10);
            context.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of(family).withSize(1280, 720));
        }
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("nightlights", name));
    }

    private static void interact(ServerPlayer player, BlockPos pos) {
        var level = player.level();
        level.getBlockState(pos).useWithoutItem(level, player,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static void verifyBlocks(MinecraftServer server) {
        var level = server.overworld();
        var player = server.getPlayerList().getPlayers().getFirst();
        var pos = SWITCH;
        int wearables = 0;
        for (var id : lights()) {
            Block block = BuiltInRegistries.BLOCK.getValue(id);
            Item item = BuiltInRegistries.ITEM.getValue(id);
            boolean ceiling = block instanceof CeilingLightBlock;
            check(block.asItem() == item, id);
            var stack = new ItemStack(item);
            var equippable = stack.get(DataComponents.EQUIPPABLE);
            check((equippable != null) == !ceiling, id);
            if (equippable != null) {
                check(equippable.slot() == EquipmentSlot.HEAD, id);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
                item.use(level, player, InteractionHand.MAIN_HAND);
                check(player.getItemBySlot(EquipmentSlot.HEAD).is(item), "equip " + id);
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                wearables++;
            }
            Direction face = ceiling ? Direction.DOWN : Direction.UP;
            BlockPos support = pos.relative(face.getOpposite());
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(support), face, support, false);
            item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            BlockState state = level.getBlockState(pos);
            check(state.is(block) && state.getValue((block instanceof CeilingLightBlock ? CeilingLightBlock.FACING : AbstractNightLightBlock.FACING)) ==
                    player.getDirection().getOpposite(), "placement " + id);
            check(state.getLightEmission() == (ceiling ? 10 : 8), id);
            var facingProperty = ceiling ? CeilingLightBlock.FACING : AbstractNightLightBlock.FACING;
            for (var direction : Direction.Plane.HORIZONTAL) {
                var oriented = state.setValue(facingProperty, direction);
                var shape = oriented.getShape(level, pos).bounds();
                if (ceiling) {
                    var expected = switch (direction) {
                        case NORTH -> Block.box(0, 5, 15, 16, 16, 16);
                        case SOUTH -> Block.box(0, 5, 0, 16, 16, 1);
                        case WEST -> Block.box(15, 5, 0, 16, 16, 16);
                        case EAST -> Block.box(0, 5, 0, 1, 16, 16);
                        default -> throw new AssertionError(direction);
                    };
                    check(shape.equals(expected.bounds()), id);
                } else {
                    int height = id.getPath().startsWith("octopus_") ? 6 : 9;
                    check(shape.equals(Block.box(3, 0, 3, 13, height, 13).bounds()), id);
                    check(oriented.getCollisionShape(level, pos).bounds().equals(shape), id);
                    check(oriented.rotate(Rotation.CLOCKWISE_90) == oriented, id);
                }
            }
            interact(player, pos);
            check(level.getBlockState(pos).getLightEmission() == (ceiling ? 10 : 13), id);
            if (ceiling) {
                check(state.getCollisionShape(level, pos).isEmpty(), id);
                check(state.rotate(Rotation.CLOCKWISE_90).getValue((block instanceof CeilingLightBlock ? CeilingLightBlock.FACING : AbstractNightLightBlock.FACING)) ==
                        state.getValue((block instanceof CeilingLightBlock ? CeilingLightBlock.FACING : AbstractNightLightBlock.FACING)).getClockWise(), id);
            } else {
                interact(player, pos);
                var off = level.getBlockState(pos);
                check(!off.getValue(AbstractLightBlock.LIT) && off.getValue(AbstractLightBlock.BRIGHTNESS) == 8, id);
                interact(player, pos);
                check(level.getBlockState(pos) == state, id);
            }
            level.setBlockAndUpdate(support, Blocks.AIR.defaultBlockState());
            check(!state.canSurvive(level, pos) && level.getBlockState(pos).isAir() == ceiling, id);
        }
        check(wearables == 48, "head slot count");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void verifyRecipes(MinecraftServer server) {
        int count = 0;
        for (var holder : server.getRecipeManager().getRecipes()) {
            var id = holder.id().identifier();
            if (!id.getNamespace().equals("nightlights")) continue;
            CraftingRecipe recipe = (CraftingRecipe) holder.value();
            List<ItemStack> grid = new ArrayList<>();
            int width, height;
            if (recipe instanceof ShapedRecipe shaped) {
                width = shaped.getWidth();
                height = shaped.getHeight();
                for (var slot : shaped.getIngredients()) grid.add(slot.map(ParityTest::sample).orElse(ItemStack.EMPTY));
            } else {
                for (var ingredient : recipe.placementInfo().ingredients()) grid.add(sample(ingredient));
                width = grid.size();
                height = 1;
            }
            var input = CraftingInput.of(width, height, grid);
            check(recipe.matches(input, server.overworld()), id);
            var result = recipe.assemble(input);
            String expected = id.getPath().replaceFirst("_(left|right)$", "");
            if (expected.equals("fairy_lights") || expected.equals("hanging_lights")) expected += "_default";
            check(result.is(block(expected).asItem()) && result.getCount() == 1, id);
            count++;
        }
        check(count == 132, "craftable recipe count " + count);
    }

    private static ItemStack sample(Ingredient ingredient) {
        return new ItemStack(ingredient.items().findFirst().orElseThrow());
    }

    private static void verifyModels(Minecraft client) {
        CreativeModeTabs.tryRebuildTabContents(client.level.enabledFeatures(), true, client.level.registryAccess());
        var entries = ModCreativeTab.NIGHT_LIGHTS_TAB.getDisplayItems();
        check(entries.size() == 82, "creative tab");
        var manager = client.getModelManager();
        var models = manager.getBlockStateModelSet();
        for (var stack : entries) {
            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            var block = BuiltInRegistries.BLOCK.getValue(id);
            for (var facing : Direction.Plane.HORIZONTAL) {
                var state = block.defaultBlockState().setValue((block instanceof CeilingLightBlock ? CeilingLightBlock.FACING : AbstractNightLightBlock.FACING), facing);
                var model = models.get(state);
                check(model != models.missingModel(), id);
                var parts = new ArrayList<BlockStateModelPart>();
                model.collectParts(RandomSource.create(1), parts);
                int faces = 0;
                for (var part : parts) {
                    var all = new ArrayList<>(part.getQuads(null));
                    for (var side : Direction.values()) all.addAll(part.getQuads(side));
                    for (var quad : all) {
                        var tex = quad.materialInfo().sprite().contents().name();
                        check(tex.getNamespace().equals("nightlights"), id + " face texture " + tex);
                        faces++;
                    }
                }
                check(faces > 0, id);
            }
            check(manager.getItemModel(id) != manager.getItemModel(Identifier.withDefaultNamespace("missingno")), id);
            var render = new ItemStackRenderState();
            for (var display : new ItemDisplayContext[]{ItemDisplayContext.GUI, ItemDisplayContext.HEAD}) {
                client.getItemModelResolver().updateForLiving(render, stack, display, client.player);
                check(!render.isEmpty(), id + " " + display);
            }
        }
    }
}
