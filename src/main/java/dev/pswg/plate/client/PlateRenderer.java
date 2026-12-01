package dev.pswg.plate.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.pswg.Galaxies;
import dev.pswg.plate.PlateBlockEntity;
import dev.pswg.plate.PlateMeal;
import dev.pswg.rendering.p3d.P3dModel;
import dev.pswg.rendering.p3d.P3dRenderer;
import dev.pswg.rendering.p3d.P3dResources;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class PlateRenderer extends BlockEntityWithoutLevelRenderer
{
	private static final ResourceLocation PLATE = Galaxies.id("block/food/plate");
	private static final ResourceLocation FALLBACK = Galaxies.id("block/food/haroun_bread");
	private static final float PLATE_SCALE = 0.625F;
	private static final double PLATE_HEIGHT = 1 / 16D;

	PlateRenderer(Minecraft client)
	{
		super(client.getBlockEntityRenderDispatcher(), client.getEntityModels());
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext display, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
	{
		var model = P3dResources.MODELS.get(PLATE);
		if (model == null)
			return;
		var layers = layers(PlateMeal.carriedServings(stack));
		pose.pushPose();
		// The NeoForge item renderer shifts the model from block coordinates to its center.
		pose.translate(0.5, 0.5, 0.5);
		switch (display)
		{
			case NONE, GROUND -> {
				pose.scale(0.5F, 0.5F, 0.5F);
				pose.translate(-0.1, 0, 0);
			}
			case HEAD, FIRST_PERSON_LEFT_HAND -> pose.translate(-0.1, 0, 0);
			case FIRST_PERSON_RIGHT_HAND -> pose.translate(0.2, 0, 0);
			case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
				pose.mulPose(Axis.YP.rotationDegrees(90));
				pose.mulPose(Axis.ZP.rotationDegrees(18));
			}
			case FIXED -> {
				pose.mulPose(Axis.ZP.rotationDegrees(45));
				pose.mulPose(Axis.YP.rotationDegrees(135));
				pose.scale(2, 2, 2);
			}
			case GUI -> {
				double height = mealHeight(layers);
				pose.translate(0, -0.15, 0.1);
				pose.mulPose(Axis.XP.rotationDegrees(45));
				pose.mulPose(Axis.YP.rotationDegrees(-45));
				float scale = (float) Math.min(1.25, 1.2 / (height + 0.55));
				pose.scale(scale, scale, scale);
				pose.translate(0, -Math.max(0, height - 0.5) * 0.45, 0);
			}
		}
		pose.scale(0.75F, 0.75F, 0.75F);
		pose.pushPose();
		pose.scale(PLATE_SCALE, PLATE_SCALE, PLATE_SCALE);
		P3dRenderer.render(model, pose, buffers, texture(PLATE), light, overlay);
		pose.popPose();
		renderServings(layers, pose, buffers, light, overlay);
		pose.popPose();
	}

	private static List<Layer> layers(List<ItemStack> servings)
	{
		var layers = new ArrayList<Layer>();
		for (var tier : PlateMeal.layout(servings).tiers())
		{
			var dishes = tier.stream().map(PlateRenderer::dish).filter(Objects::nonNull).toList();
			double rise = dishes.stream().mapToDouble(Dish::rise).max().orElse(0);
			double height = dishes.stream().mapToDouble(dish -> dish.model().modelBounds().getYsize()).max().orElse(0);
			layers.add(new Layer(dishes, rise, height));
		}
		return layers;
	}

	private static @Nullable Dish dish(ItemStack serving)
	{
		var item = BuiltInRegistries.ITEM.getKey(serving.getItem());
		var modelId = item.withPrefix("block/food/");
		var model = P3dResources.MODELS.get(modelId);
		if (model == null)
		{
			modelId = FALLBACK;
			model = P3dResources.MODELS.get(modelId);
		}
		if (model == null)
			return null;
		double rise = switch (item.toString())
		{
			case "pswg:meiloorun", "pswg:pallie_fruit" -> 5 / 16D;
			case "pswg:bantha_cookie" -> 3 / 16D;
			case "pswg:deb_deb" -> 8 / 16D;
			default -> model.modelBounds().getYsize();
		};
		return new Dish(model, texture(modelId), rise);
	}

	private static ResourceLocation texture(ResourceLocation model)
	{
		return model.withPath(path -> "textures/block/model/" + path.substring("block/".length()) + ".png");
	}

	private static double mealHeight(List<Layer> layers)
	{
		double y = PLATE_HEIGHT;
		double max = y;
		for (var layer : layers)
		{
			max = Math.max(max, y + layer.height());
			y += layer.rise();
		}
		return max;
	}

	private static void renderServings(List<Layer> layers, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
	{
		double y = PLATE_HEIGHT;
		for (var layer : layers)
		{
			int count = layer.dishes().size();
			for (int i = 0; i < count; i++)
			{
				var dish = layer.dishes().get(i);
				pose.pushPose();
				pose.translate(0, y - dish.model().modelBounds().minY, 0);
				if (count > 1)
				{
					pose.mulPose(Axis.YP.rotationDegrees(360F * (i + 1) / count));
					pose.translate(-0.2, 0, -0.2);
				}
				P3dRenderer.render(dish.model(), pose, buffers, dish.texture(), light, overlay);
				pose.popPose();
			}
			y += layer.rise();
		}
	}

	private record Dish(P3dModel model, ResourceLocation texture, double rise)
	{
	}

	private record Layer(List<Dish> dishes, double rise, double height)
	{
	}

	static final class Placed implements BlockEntityRenderer<PlateBlockEntity>
	{
		@Override
		public void render(PlateBlockEntity plate, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay)
		{
			if (plate.servings().isEmpty())
				return;
			pose.pushPose();
			pose.translate(0.5, 0, 0.5);
			renderServings(layers(plate.servings()), pose, buffers, light, overlay);
			pose.popPose();
		}

		@Override
		public AABB getRenderBoundingBox(PlateBlockEntity plate)
		{
			return new AABB(plate.getBlockPos()).inflate(0.25, 0, 0.25)
					.expandTowards(0, plate.servings().size() * 0.65, 0);
		}
	}
}
