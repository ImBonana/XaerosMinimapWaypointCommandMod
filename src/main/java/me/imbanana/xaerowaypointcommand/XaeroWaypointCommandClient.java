package me.imbanana.xaerowaypointcommand;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.coordinates.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.common.misc.OptimizedMath;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.MinimapLogs;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.set.WaypointSet;
import xaero.hud.minimap.world.MinimapDimensionHelper;
import xaero.hud.minimap.world.MinimapWorld;
import xaero.hud.minimap.world.MinimapWorldManager;
import xaero.hud.minimap.world.container.MinimapWorldContainer;
import xaero.hud.path.XaeroPath;

import java.awt.*;
import java.io.IOException;

public class XaeroWaypointCommandClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((commandDispatcher, commandBuildContext) -> {
            commandDispatcher.register(ClientCommands.literal("wp")
                    .then(
                            ClientCommands.argument("pos3d", BlockPosArgument.blockPos()).then(
                                    ClientCommands.argument("name", StringArgumentType.string())
                                            .executes(context -> {
                                                BlockPos blockPos = getBlockPos(context, "pos3d");
                                                String name = StringArgumentType.getString(context, "name");

                                                return execute(blockPos, name, context.getSource().getLevel().dimension(), String.valueOf(name.charAt(0)).toUpperCase());
                                            })
                                            .then(ClientCommands.argument("dimension", DimensionArgument.dimension())
                                                    .executes(context -> {
                                                        BlockPos blockPos = getBlockPos(context, "pos3d");
                                                        String name = StringArgumentType.getString(context, "name");
                                                        ResourceKey<Level> dimId = getDimension(context, "dimension");

                                                        return execute(blockPos, name, dimId, String.valueOf(name.charAt(0)).toUpperCase());
                                                    })
                                                    .then(ClientCommands.argument("icon", StringArgumentType.word())
                                                            .executes(context -> {
                                                                BlockPos blockPos = getBlockPos(context, "pos3d");
                                                                String name = StringArgumentType.getString(context, "name");
                                                                ResourceKey<Level> dimId = getDimension(context, "dimension");
                                                                String icon = StringArgumentType.getString(context, "icon");

                                                                return execute(blockPos, name, dimId, icon);
                                                            })
                                                    )
                                            )
                            )
                    )
                    .then(
                            ClientCommands.argument("pos2d", Vec2Argument.vec2()).then(
                                    ClientCommands.argument("name", StringArgumentType.string())
                                            .executes(context -> {
                                                Vec2 pos2d = getVec2(context, "pos2d");
                                                String name = StringArgumentType.getString(context, "name");

                                                BlockPos blockPos = new BlockPos((int) pos2d.x, (int) context.getSource().getPosition().y, (int) pos2d.y);

                                                return execute(blockPos, name, context.getSource().getLevel().dimension(), String.valueOf(name.charAt(0)).toUpperCase());
                                            })
                                            .then(ClientCommands.argument("dimension", DimensionArgument.dimension())
                                                    .executes(context -> {
                                                        Vec2 pos2d = getVec2(context, "pos2d");
                                                        String name = StringArgumentType.getString(context, "name");
                                                        ResourceKey<Level> dimId = getDimension(context, "dimension");

                                                        BlockPos blockPos = new BlockPos((int) pos2d.x, (int) context.getSource().getPosition().y, (int) pos2d.y);

                                                        return execute(blockPos, name, dimId, String.valueOf(name.charAt(0)).toUpperCase());
                                                    })
                                                    .then(ClientCommands.argument("icon", StringArgumentType.word())
                                                            .executes(context -> {
                                                                Vec2 pos2d = getVec2(context, "pos2d");
                                                                String name = StringArgumentType.getString(context, "name");
                                                                ResourceKey<Level> dimId = getDimension(context, "dimension");
                                                                String icon = StringArgumentType.getString(context, "icon");

                                                                BlockPos blockPos = new BlockPos((int) pos2d.x, (int) context.getSource().getPosition().y, (int) pos2d.y);

                                                                return execute(blockPos, name, dimId, icon);
                                                            })
                                                    )
                                            )
                            )
                    )
            );
        });
    }

    private static int execute(BlockPos blockPos, String name, ResourceKey<Level> dimension, String icon) {
        MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
        MinimapWorldManager worldManager = session.getWorldManager();
        MinimapDimensionHelper dimensionHelper = session.getDimensionHelper();

        // IDK what this code do, but it's working
        String dimDir = dimensionHelper.getDimensionDirectoryName(dimension);
        XaeroPath dimPath = session.getWorldState().getAutoRootContainerPath().resolve(dimDir);
        MinimapWorldContainer worldContainer = worldManager.getWorldContainer(dimPath);
        MinimapWorld autoWorld = worldManager.getAutoWorld();
        MinimapWorld destinationWorld;
        if (worldContainer == autoWorld.getContainer()) {
            destinationWorld = autoWorld;
        } else {
            destinationWorld = worldContainer.getFirstWorldConnectedTo(autoWorld);
            if (destinationWorld == null) {
                destinationWorld = worldContainer.getFirstWorld();
            }

            if (destinationWorld == null) {
                destinationWorld = worldContainer.addWorld(session.getWorldStateUpdater().getPotentialWorldNode(dimension, false));
            }
        }

        WaypointSet currentSet = destinationWorld.getCurrentWaypointSet();

        double dimDiv = dimensionHelper.getDimensionDivision(destinationWorld);
        Waypoint waypoint = new Waypoint(OptimizedMath.myFloor(blockPos.getX() * dimDiv), blockPos.getY(), OptimizedMath.myFloor(blockPos.getZ() * dimDiv), name, icon, WaypointColor.getRandom());

        currentSet.add(waypoint, true);

        try {
            session.getWorldManagerIO().saveWorld(destinationWorld);
        } catch (IOException e) {
            MinimapLogs.LOGGER.error("suppressed exception", e);
        }

        return 1;
    }

    private static BlockPos getBlockPos(final CommandContext<FabricClientCommandSource> context, final String name) {
        return context.<Coordinates>getArgument(name, Coordinates.class).getBlockPos(new CommandSourceStack(null, context.getSource().getPosition(), context.getSource().getRotation(), null, PermissionSet.NO_PERMISSIONS, null, null, null, null));
    }

    private static ResourceKey<Level> getDimension(final CommandContext<FabricClientCommandSource> context, final String name) {
        Identifier location = context.getArgument(name, Identifier.class);
        return ResourceKey.create(Registries.DIMENSION, location);
    }

    private static Vec2 getVec2(final CommandContext<FabricClientCommandSource> context, final String name) {
        WorldCoordinates coordinates = (WorldCoordinates) context.<Coordinates>getArgument(name, Coordinates.class);
        Vec3 pos = context.getSource().getPosition();
        return new Vec2((float) coordinates.x().get(pos.x), (float) coordinates.z().get(pos.z));
    }
}
