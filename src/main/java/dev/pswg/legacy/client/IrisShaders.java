package dev.pswg.legacy.client;

import dev.pswg.Galaxies;
import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

final class IrisShaders
{
	private static MethodHandle active = shaderPackCheck();

	static boolean active()
	{
		if (active == null)
			return false;
		try
		{
			return (boolean) active.invokeExact();
		}
		catch (Throwable e)
		{
			Galaxies.LOGGER.warn("Iris shader pack check failed", e);
			active = null;
			return false;
		}
	}

	private static MethodHandle shaderPackCheck()
	{
		if (!ModList.get().isLoaded("iris"))
			return null;
		try
		{
			var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class))
					.bindTo(api.getMethod("getInstance").invoke(null));
		}
		catch (ReflectiveOperationException | LinkageError e)
		{
			Galaxies.LOGGER.warn("Could not access the Iris shader pack API", e);
			return null;
		}
	}

	private IrisShaders() {}
}
