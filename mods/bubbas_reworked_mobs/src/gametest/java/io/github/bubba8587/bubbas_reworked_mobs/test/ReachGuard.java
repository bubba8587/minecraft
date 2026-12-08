// dte:C1
package io.github.bubba8587.bubbas_reworked_mobs.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;

/**
 * A level as a worldgen region sees it: every read or write of a chunk more than one chunk from the one being built is
 * recorded, as vanilla's region logs "Detected unsafe terrain read during worldgen" (write radius 1 at features).
 */
final class ReachGuard {
	private ReachGuard() {
	}

	static WorldGenLevel wrap(ServerLevel level, ChunkPos building, String label, List<String> faults) {
		return (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(), new Class<?>[] {WorldGenLevel.class}, (proxy, method, args) -> {
			int[] chunk = chunkOf(method.getName(), args);
			if (chunk != null && Math.max(Math.abs(chunk[0] - building.x()), Math.abs(chunk[1] - building.z())) > 1) {
				faults.add(label + method.getName() + " of chunk " + chunk[0] + "," + chunk[1] + " building " + building.x() + "," + building.z());
			}
			try {
				return method.invoke(level, args);
			} catch (InvocationTargetException e) {
				throw e.getCause();
			}
		});
	}

	private static int[] chunkOf(String name, Object[] args) {
		if (args == null || args.length == 0) {
			return null;
		}
		if (args[0] instanceof BlockPos pos) {
			return new int[] {pos.getX() >> 4, pos.getZ() >> 4};
		}
		if (name.equals("getHeight") && args.length == 3 && args[1] instanceof Integer x && args[2] instanceof Integer z) {
			return new int[] {x >> 4, z >> 4};
		}
		if (name.equals("getChunk") && args.length >= 2 && args[0] instanceof Integer x && args[1] instanceof Integer z) {
			return new int[] {x, z};
		}
		return null;
	}
}
