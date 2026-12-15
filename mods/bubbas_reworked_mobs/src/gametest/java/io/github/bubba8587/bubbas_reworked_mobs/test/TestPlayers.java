// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * Real players for server game tests, shared by every test class. The helper's own in-level mock player is creative,
 * which monsters, Wardens and debuffs ignore; these are connected players on the server's player list (so messages,
 * the player list and targeting work). One made with a helper is taken off when its test is done, pass or fail; a
 * leftover player sets off the next test placed there (a nest drops on it, a mob chases it).
 */
final class TestPlayers {
	private TestPlayers() {
	}

	/** A survival player in the level, at the level's spawn until moved. */
	static ServerPlayer survival(GameTestHelper helper) {
		ServerPlayer player = survival(helper.getLevel());
		removeWhenDone(helper, player);
		return player;
	}

	private static void removeWhenDone(GameTestHelper helper, ServerPlayer player) {
		io.github.bubba8587.shared.test.TestCleanup.whenDone(helper, () -> remove(player));
	}

	/** A survival player in {@code level} (client tests, which have no helper). */
	static ServerPlayer survival(ServerLevel level) {
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-survivor"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}
		};
		join(level, player, cookie);
		GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
		return player;
	}

	/** A survival player standing on the floor at (x, 1, z) in test coordinates, facing {@code yRot}. */
	static ServerPlayer survivalAt(GameTestHelper helper, double x, double z, float yRot) {
		ServerPlayer player = survival(helper);
		Vec3 abs = helper.absoluteVec(new Vec3(x, 1.0, z));
		player.snapTo(abs.x, abs.y, abs.z, yRot, 0.0F);
		player.setYHeadRot(yRot);
		player.setOnGround(true);
		return player;
	}

	static ServerPlayer survivalAt(GameTestHelper helper, double x, double z) {
		return survivalAt(helper, x, z, 0.0F);
	}

	/** A connected player in {@code mode} (the game mode set the normal way, so it can be changed later). */
	static ServerPlayer connected(GameTestHelper helper, GameType mode) {
		ServerLevel level = helper.getLevel();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		join(level, player, cookie);
		player.setGameMode(mode);
		removeWhenDone(helper, player);
		return player;
	}

	static void remove(GameTestHelper helper, ServerPlayer player) {
		remove(player);
	}

	static void remove(ServerPlayer player) {
		var list = player.level().getServer().getPlayerList();
		if (list.getPlayer(player.getUUID()) == player) {
			list.remove(player);
		}
	}

	/** The packets the server sent each test player, in a channel nobody reads: drain it to count them. */
	private static final java.util.Map<ServerPlayer, EmbeddedChannel> CHANNELS = new java.util.WeakHashMap<>();

	/** What the server has sent {@code player} since the last drain, then empties it. */
	static java.util.List<Object> drainSent(ServerPlayer player) {
		EmbeddedChannel channel = CHANNELS.get(player);
		java.util.List<Object> sent = new java.util.ArrayList<>();
		for (Object message; channel != null && (message = channel.readOutbound()) != null; ) {
			sent.add(message);
		}
		return sent;
	}

	private static void join(ServerLevel level, ServerPlayer player, CommonListenerCookie cookie) {
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		CHANNELS.put(player, new EmbeddedChannel(connection));
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
	}
}
