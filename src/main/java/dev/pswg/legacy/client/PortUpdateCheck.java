package dev.pswg.legacy.client;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import dev.pswg.Galaxies;
import dev.pswg.GalaxiesConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Galaxies.MODID, value = Dist.CLIENT)
public final class PortUpdateCheck
{
	private static final String REPOSITORY = "Mr-ConQueso/GalaxiesParzisStarWarsMod";
	private static final String RELEASE_LINK = "https://github.com/" + REPOSITORY + "/releases/tag/";
	private static CompletableFuture<Release> check;
	private static boolean announced;

	@SubscribeEvent
	public static void login(ClientPlayerNetworkEvent.LoggingIn event)
	{
		if (!FMLEnvironment.production || GalaxiesConfig.DISABLE_UPDATE_CHECK.isTrue()
				|| !FMLConfig.getBoolConfigValue(FMLConfig.ConfigValue.VERSION_CHECK) || announced)
			return;
		if (check == null)
		{
			var local = ModList.get().getModContainerById(Galaxies.MODID).orElseThrow().getModInfo().getVersion();
			var request = HttpRequest.newBuilder(URI.create("https://api.github.com/repos/" + REPOSITORY + "/releases"))
					.header("Accept", "application/vnd.github+json").timeout(Duration.ofSeconds(5)).build();
			var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
			check = client.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
				if (response.statusCode() != 200)
				{
					Galaxies.LOGGER.debug("PSWG release check returned HTTP {}", response.statusCode());
					return null;
				}
				var releases = new Gson().fromJson(response.body(), Release[].class);
				if (releases == null)
					return null;
				return Arrays.stream(releases).filter(Release::isVersioned)
						.filter(release -> release.version().compareTo(local) > 0)
						.max(Comparator.comparing(Release::version)).orElse(null);
			}).exceptionally(error -> {
				Galaxies.LOGGER.debug("PSWG release check failed", error);
				return null;
			});
		}
		var minecraft = Minecraft.getInstance();
		check.thenAccept(release -> {
			if (release != null)
				minecraft.execute(() -> {
					if (minecraft.player == null || announced)
						return;
					var link = Component.literal("GitHub").withStyle(style -> style.withColor(ChatFormatting.AQUA)
							.withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, release.url())));
					minecraft.player.displayClientMessage(Component.translatable("msg.pswg.update", release.tag(), link), false);
					announced = true;
				});
		});
	}

	private record Release(@SerializedName("tag_name") String tag, @SerializedName("html_url") String url)
	{
		boolean isVersioned()
		{
			return tag != null && tag.matches("v?\\d+\\.\\d+\\.\\d+(?:[-+][\\w.+-]+)?")
					&& url != null && url.startsWith(RELEASE_LINK);
		}

		DefaultArtifactVersion version()
		{
			String version = tag.startsWith("v") ? tag.substring(1) : tag;
			return new DefaultArtifactVersion(version.split("\\+", 2)[0]);
		}
	}

	private PortUpdateCheck() {}
}
