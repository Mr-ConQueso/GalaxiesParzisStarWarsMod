package dev.pswg.species.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.pswg.Galaxies;
import dev.pswg.species.Species;
import dev.pswg.species.Species.Appearance;
import dev.pswg.species.SpeciesNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

final class SpeciesScreen extends Screen
{
	private static final ResourceLocation BACKGROUND = Galaxies.id("textures/gui/character/background.png");
	private static final ResourceLocation ICONS = Galaxies.id("textures/gui/character/icons.png");
	private static final Map<String, Integer> PORTRAITS = Map.ofEntries(
			Map.entry("aqualish", 8), Map.entry("arcona", 22), Map.entry("bith", 12), Map.entry("chagrian", 9), Map.entry("chiss", 3),
			Map.entry("devaronian", 5), Map.entry("duros", 7), Map.entry("gotal", 18), Map.entry("gran", 20),
			Map.entry("human", 2), Map.entry("iktotchi", 17), Map.entry("jawa", 1), Map.entry("kyuzo", 23), Map.entry("mimbanese", 21),
			Map.entry("mon_calamari", 16), Map.entry("ongree", 19), Map.entry("pantoran", 4),
			Map.entry("rodian", 11), Map.entry("togruta", 10), Map.entry("trandoshan", 14), Map.entry("twilek", 6), Map.entry("wookiee", 13));
	private static final List<String> SPECIES = Species.PROFILES.keySet().stream().sorted().toList();
	private static final int WIDTH = 427;
	private static final int HEIGHT = 240;
	private static final int ROW_HEIGHT = 25;
	private static final int THUMB_HEIGHT = 15;
	private static final int DARK = 0xff000000;
	private static final int WHITE = 0xffffffff;

	private final int target;
	private final ListPanel leftList = new ListPanel(7, 25, 79, 190, 88);
	private final ListPanel rightList = new ListPanel(260, 41, 150, 117, 415);
	private Appearance selected;
	private boolean female;
	private boolean customizing;
	private String option;
	private float scale;
	private int left;
	private int top;
	private float yaw;
	private ListPanel draggingList;
	private int draggingChannel = -1;
	private int dragColor;
	private boolean rotating;
	private Control hovered;
	private long hoverStart;

	SpeciesScreen(int target, Appearance selected)
	{
		super(Component.translatable("screen.pswg.character"));
		this.target = target;
		this.selected = selected;
		female = selected.female();
	}

	@Override
	protected void init()
	{
		scale = Math.min(1, Math.min(width / (float) WIDTH, height / (float) HEIGHT));
		left = width / 2 - (int)(426 * scale) / 2;
		top = height / 2 - (int)(HEIGHT * scale) / 2;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial)
	{
		graphics.fillGradient(0, 0, width, height, 0xc0101010, 0xd0101010);
		int x = localX(mouseX);
		int y = localY(mouseY);
		var pose = graphics.pose();
		pose.pushPose();
		pose.translate(left, top, 0);
		pose.scale(scale, scale, 1);

		blit(graphics, 0, 0, 0, 0, WIDTH, HEIGHT);
		leftList.draw(graphics, leftEntries(), x, y, !customizing);
		if (customizing)
			rightList.draw(graphics, rightEntries(), x, y, false);
		else
			rightList.drawBackground(graphics);

		renderPreview(graphics);
		graphics.drawString(font, title, 9, 9, 0xff404040, false);
		renderDetails(graphics, x, y);

		Control underMouse = null;
		for (var control : Control.values())
		{
			if (!control.visible(customizing))
				continue;
			int controlX = control.x(customizing);
			boolean active = control.enabled(selected);
			boolean over = control.contains(customizing, x, y);
			int u = control.u + (control == Control.GENDER && female ? 40 : 0);
			blit(graphics, controlX, 210, u + (over && active ? control.width : 0), control.v, control.width, 18);
			if (over)
				underMouse = control;
		}
		pose.popPose();

		long now = System.currentTimeMillis();
		if (hovered != underMouse)
		{
			hovered = underMouse;
			hoverStart = now;
		}
		if (hovered != null && now - hoverStart > 1000)
			graphics.renderTooltip(font, Component.translatable(hovered == Control.GENDER && female
					? "screen.pswg.female" : hovered.label), mouseX, mouseY);
	}

	private void renderDetails(GuiGraphics graphics, int mouseX, int mouseY)
	{
		if (selected.profile() != null)
		{
			var name = selected.name();
			int labelOffset = -font.width(name) / 2;
			var pose = graphics.pose();
			pose.pushPose();
			pose.translate(344, 15, 0);
			pose.scale(2, 2, 1);
			graphics.drawString(font, name, labelOffset, 0, DARK, false);
			pose.popPose();
			portrait(graphics, 320 + 2 * labelOffset, 12, selected.species(), false);
		}

		if (!customizing || option == null)
		{
			String key = customizing ? "screen.pswg.character.choose_option" : selected.profile() == null
					? "screen.pswg.character.choose_species" : "lore.species.pswg." + selected.species() + ".description";
			int y = 40;
			for (var line : font.split(Component.translatable(key), 150))
			{
				graphics.drawString(font, line, 260, y, DARK, false);
				y += font.lineHeight;
			}
		}
		else if (Species.isCustomColor(option))
		{
			int color = draggingChannel >= 0 ? dragColor : selectedColor();
			blit(graphics, 270, 178, 16, 251, 25, 25);
			graphics.fill(270, 178, 295, 203, color);
			drawColorSlider(graphics, mouseX, mouseY, color, 0, 270, 165, 140);
			for (int channel = 1; channel <= 3; channel++)
				drawColorSlider(graphics, mouseX, mouseY, color, channel, 305, 168 + 10 * channel, 105);
		}
	}

	private void drawColorSlider(GuiGraphics graphics, int mouseX, int mouseY, int color, int channel, int x, int y, int width)
	{
		int v = 430 + 6 * channel;
		blit(graphics, x, y, 0, v, 4, 4);
		stretch(graphics, x + 4, y, width - 9, 4, 0, 424, 8, 4);
		blit(graphics, x + width - 5, y, 5, v, 5, 4);
		int value = color >>> (24 - 8 * channel) & 255;
		int thumb = x + value * (width - 6) / 255;
		boolean over = mouseX >= thumb && mouseX < thumb + 6 && mouseY >= y - 2 && mouseY < y + 6;
		blit(graphics, thumb, y - 2, over || draggingChannel == channel ? 6 : 0, 268, 6, 8);
	}

	private void renderPreview(GuiGraphics graphics)
	{
		if (minecraft.level == null || !(minecraft.level.getEntity(target) instanceof LivingEntity actor))
			return;

		float body = actor.yBodyRot;
		float entityYaw = actor.getYRot();
		float pitch = actor.getXRot();
		float lastHead = actor.yHeadRotO;
		float head = actor.yHeadRot;
		float walk = actor.walkAnimation.speed();
		try
		{
			actor.yBodyRot = actor.yHeadRot = actor.yHeadRotO = 180 + yaw;
			actor.setYRot(180 + yaw);
			actor.setXRot(0);
			actor.walkAnimation.setSpeed(0);
			var pose = graphics.pose();
			var dispatcher = minecraft.getEntityRenderDispatcher();
			pose.pushPose();
			pose.translate(182, 190, 50);
			// The Fabric camera rotates the view while keeping the model's lighting fixed.
			pose.last().pose().rotateX(-22 * Mth.DEG_TO_RAD).rotateY(-45 * Mth.DEG_TO_RAD).scale(80, 80, -80);
			pose.mulPose(Axis.ZP.rotationDegrees(180));
			Lighting.setupForEntityInInventory();
			dispatcher.setRenderShadow(false);
			try
			{
				SpeciesClient.preview(actor, selected, () -> RenderSystem.runAsFancy(() -> dispatcher.render(
						actor, 0, 0, 0, 0, 1, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT)));
				graphics.flush();
			}
			finally
			{
				dispatcher.setRenderShadow(true);
				Lighting.setupFor3DItems();
				pose.popPose();
			}
		}
		finally
		{
			actor.yBodyRot = body;
			actor.setYRot(entityYaw);
			actor.setXRot(pitch);
			actor.yHeadRotO = lastHead;
			actor.yHeadRot = head;
			actor.walkAnimation.setSpeed(walk);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (button != 0)
			return super.mouseClicked(mouseX, mouseY, button);

		int x = localX(mouseX);
		int y = localY(mouseY);
		for (var control : Control.values())
		{
			if (!control.visible(customizing) || !control.contains(customizing, x, y))
				continue;
			if (control.enabled(selected))
				activate(control);
			return true;
		}

		var leftEntries = leftEntries();
		var rightEntries = rightEntries();
		if (leftList.trackContains(x, y, leftEntries.size()))
			draggingList = leftList;
		else if (customizing && rightList.trackContains(x, y, rightEntries.size()))
			draggingList = rightList;
		if (draggingList != null)
		{
			draggingList.drag(y, draggingList == leftList ? leftEntries.size() : rightEntries.size());
			return true;
		}

		int row = leftList.rowAt(x, y, leftEntries.size());
		if (row >= 0)
		{
			if (customizing)
			{
				option = leftEntries.get(row);
				rightList.scroll = 0;
			}
			else
			{
				String species = leftEntries.get(row);
				if (!species.equals(selected.species()))
					selected = Species.create(species, female);
			}
			return true;
		}
		row = rightList.rowAt(x, y, rightEntries.size());
		if (customizing && row >= 0)
		{
			setOption(option, rightEntries.get(row));
			return true;
		}
		if (customizing && option != null && Species.isCustomColor(option))
		{
			if (x >= 270 && x < 410 && y >= 163 && y < 171)
				draggingChannel = 0;
			else if (x >= 305 && x < 410 && y >= 176 && y < 206)
				draggingChannel = 1 + (y - 176) / 10;
			if (draggingChannel >= 0)
			{
				dragColor = selectedColor();
				updateColor(x);
				return true;
			}
		}
		rotating = x >= 100 && x < 260 && y >= 25 && y < 208;
		return rotating || super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY)
	{
		if (button == 0 && draggingList != null)
		{
			draggingList.drag(localY(mouseY), draggingList == leftList ? leftEntries().size() : rightEntries().size());
			return true;
		}
		if (button == 0 && draggingChannel >= 0)
		{
			updateColor(localX(mouseX));
			return true;
		}
		if (button == 0 && rotating)
		{
			yaw = Mth.wrapDegrees(yaw - (float)(deltaX / scale));
			return true;
		}
		return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button)
	{
		if (button == 0 && (draggingList != null || draggingChannel >= 0 || rotating))
		{
			draggingList = null;
			if (draggingChannel >= 0)
				setOption(option, serializeColor(dragColor));
			draggingChannel = -1;
			rotating = false;
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical)
	{
		int x = localX(mouseX);
		int y = localY(mouseY);
		if (leftList.scroll(x, y, vertical, leftEntries().size()))
			return true;
		return customizing && rightList.scroll(x, y, vertical, rightEntries().size());
	}

	private void activate(Control control)
	{
		switch (control)
		{
			case RANDOM -> randomize();
			case GENDER -> {
				female = !female;
				if (selected.profile() != null)
					selected = new Appearance(selected.species(), female, selected.options());
			}
			case NEXT, BACK -> {
				customizing = control == Control.NEXT;
				option = null;
				leftList.scroll = rightList.scroll = 0;
			}
			case CLEAR -> apply(Species.DEFAULT);
			case APPLY -> apply(selected);
			case SAVE, EXPORT -> { } // The Fabric atlas reserves these buttons for presets.
		}
	}

	private void apply(Appearance appearance)
	{
		if (minecraft.getConnection() != null)
			PacketDistributor.sendToServer(new SpeciesNetwork.Select(target, appearance));
		onClose();
	}

	private void randomize()
	{
		if (selected.profile() == null)
			return;

		var random = ThreadLocalRandom.current();
		var options = new LinkedHashMap<String, String>();
		selected.profile().options().forEach((key, values) -> {
			String value = Species.isCustomColor(key) ? serializeColor(random.nextInt())
					: values.contains("none") && random.nextBoolean() ? "none" : values.get(random.nextInt(values.size()));
			options.put(key, value);
		});
		selected = Species.validate(new Appearance(selected.species(), female, options)).orElse(selected);
	}

	private int selectedColor()
	{
		String value = selected.value(option);
		int color = Integer.parseUnsignedInt(value, 16);
		return value.length() == 6 ? color | 0xff000000 : color;
	}

	private static String serializeColor(int color)
	{
		return color >>> 24 == 255 ? String.format(Locale.ROOT, "%06x", color & 0xffffff)
				: String.format(Locale.ROOT, "%08x", color);
	}

	private void updateColor(int x)
	{
		int shift = 24 - 8 * draggingChannel;
		int start = draggingChannel == 0 ? 273 : 308;
		int travel = draggingChannel == 0 ? 134 : 99;
		int value = Mth.clamp(Math.round((x - start) * 255F / travel), 0, 255);
		dragColor = (dragColor & ~(255 << shift)) | value << shift;
	}

	private void setOption(String key, String value)
	{
		var options = new LinkedHashMap<>(selected.options());
		options.put(key, value);
		selected = Species.validate(new Appearance(selected.species(), female, options)).orElse(selected);
	}

	private List<String> leftEntries()
	{
		return customizing ? List.copyOf(selected.profile().options().keySet()) : SPECIES;
	}

	private List<String> rightEntries()
	{
		return option == null || Species.isCustomColor(option) ? List.of() : selected.profile().options().get(option);
	}

	private String optionKey(String key)
	{
		return "species.pswg." + (key.startsWith("humanoid_") ? "humanoid" : selected.species()) + "." + key;
	}

	private Component optionLabel(String key, String value)
	{
		String translation = optionKey(key) + (key.endsWith("hair_color") ? ".preset." : ".") + value;
		String fallback = value.replace('_', ' ');
		return Component.translatableWithFallback(translation, fallback);
	}

	private int localX(double screenX) { return Mth.floor((screenX - left) / scale); }
	private int localY(double screenY) { return Mth.floor((screenY - top) / scale); }
	private int screenX(int x) { return left + Math.round(x * scale); }
	private int screenY(int y) { return top + Math.round(y * scale); }
	@Override public boolean isPauseScreen() { return false; }

	private static void portrait(GuiGraphics graphics, int x, int y, String species, boolean highlighted)
	{
		if (highlighted)
			graphics.blit(ICONS, x, y, 0, 280, 20, 20, 512, 512);
		graphics.blit(ICONS, x, y, 20 * PORTRAITS.get(species), 280, 20, 20, 512, 512);
	}

	private static void blit(GuiGraphics graphics, int x, int y, int u, int v, int width, int height)
	{
		graphics.blit(BACKGROUND, x, y, u, v, width, height, 512, 512);
	}

	private static void stretch(GuiGraphics graphics, int x, int y, int width, int height, int u, int v, int sourceWidth, int sourceHeight)
	{
		graphics.blit(BACKGROUND, x, y, width, height, u, v, sourceWidth, sourceHeight, 512, 512);
	}

	private final class ListPanel
	{
		private final int x, y, width, height, track;
		private int scroll;

		ListPanel(int x, int y, int width, int height, int track)
		{
			this.x = x;
			this.y = y;
			this.width = width;
			this.height = height;
			this.track = track;
		}

		void drawBackground(GuiGraphics graphics)
		{
			stretch(graphics, x, y, width, height, 10, 241, 8, 8);
		}

		void draw(GuiGraphics graphics, List<String> entries, int mouseX, int mouseY, boolean speciesList)
		{
			drawBackground(graphics);
			graphics.enableScissor(screenX(x), screenY(y), screenX(x + width), screenY(y + height));
			int hoveredRow = draggingList == this ? -1 : rowAt(mouseX, mouseY, entries.size());
			for (int i = scroll / ROW_HEIGHT; i < entries.size(); i++)
			{
				int row = y + 2 + i * ROW_HEIGHT - scroll;
				if (row >= y + height)
					break;
				String entry = entries.get(i);
				boolean highlighted;
				Component label;
				int indent;
				if (speciesList)
				{
					highlighted = i == hoveredRow || entry.equals(selected.species());
					portrait(graphics, x, row, entry, highlighted);
					label = Component.translatable("species.pswg." + entry);
					indent = 27;
				}
				else if (this == leftList)
				{
					highlighted = i == hoveredRow || entry.equals(option);
					label = Component.translatable(optionKey(entry));
					indent = 7;
				}
				else
				{
					highlighted = i == hoveredRow || entry.equals(selected.value(option));
					label = optionLabel(option, entry);
					indent = 7;
				}
				int color = highlighted ? WHITE : DARK;
				if (speciesList)
				{
					float labelScale = Math.min(1F, (width - indent) / (float)Math.max(1, font.width(label)));
					var pose = graphics.pose();
					pose.pushPose();
					pose.translate(x + indent, row + 6 + (1 - labelScale) * font.lineHeight / 2, 0);
					pose.scale(labelScale, labelScale, 1);
					graphics.drawString(font, label, 0, 0, color, false);
					pose.popPose();
				}
				else
				{
					var lines = font.split(label, width);
					if (!lines.isEmpty())
						graphics.drawString(font, lines.getFirst(), x + indent, row + 6, color, false);
				}
			}
			graphics.disableScissor();

			int trackY = this == leftList ? 25 : 42;
			int trackHeight = this == leftList ? 190 : 115;
			blit(graphics, track + 2, trackY - 1, 0, 241, 3, 3);
			stretch(graphics, track + 2, trackY + 2, 3, trackHeight - 4, 5, 241, 3, 8);
			blit(graphics, track + 2, trackY + trackHeight - 2, 0, 246, 3, 3);
			int overflow = overflow(entries.size());
			if (overflow > 0)
			{
				int thumb = thumbStart() + scroll * thumbTravel() / overflow;
				boolean hovered = mouseX >= track && mouseX < track + 7 && mouseY >= thumb && mouseY < thumb + THUMB_HEIGHT;
				blit(graphics, track, thumb, hovered || draggingList == this ? 7 : 0, 251, 7, THUMB_HEIGHT);
			}
		}

		private int overflow(int size) { return Math.max(0, size * ROW_HEIGHT - height); }
		private int thumbStart() { return this == leftList ? y - 1 : y; }
		private int thumbTravel() { return (this == leftList ? height + 2 : height) - THUMB_HEIGHT; }

		int rowAt(int mouseX, int mouseY, int size)
		{
			if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height)
				return -1;
			int row = (mouseY - y + scroll) / ROW_HEIGHT;
			return row < size ? row : -1;
		}

		boolean trackContains(int mouseX, int mouseY, int size)
		{
			return overflow(size) > 0 && mouseX >= track && mouseX < track + 7
					&& mouseY >= thumbStart() && mouseY < thumbStart() + thumbTravel() + THUMB_HEIGHT;
		}

		void drag(int mouseY, int size)
		{
			float progress = (mouseY - thumbStart() - THUMB_HEIGHT / 2F) / thumbTravel();
			scroll = Math.round(overflow(size) * Mth.clamp(progress, 0, 1));
		}

		boolean scroll(int mouseX, int mouseY, double amount, int size)
		{
			if (!trackContains(mouseX, mouseY, size)
					&& (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height))
				return false;
			scroll = Mth.clamp(scroll - (int)Math.round(amount * ROW_HEIGHT), 0, overflow(size));
			return true;
		}
	}

	private enum Control
	{
		RANDOM(128, 128, 0, 344, 20, "screen.pswg.random"),
		GENDER(218, 158, 0, 404, 20, "screen.pswg.male"),
		NEXT(313, -1, 0, 304, 42, "screen.pswg.character.next_page"),
		CLEAR(365, -1, 86, 324, 42, "screen.pswg.character.clear_species"),
		BACK(-1, 313, 86, 304, 42, "screen.pswg.character.previous_page"),
		APPLY(-1, 365, 0, 324, 42, "screen.pswg.apply"),
		SAVE(-1, 188, 0, 364, 20, "screen.pswg.save_preset"),
		EXPORT(-1, 218, 0, 384, 20, "screen.pswg.export_preset");

		private final int speciesX, optionsX, u, v, width;
		private final String label;

		Control(int speciesX, int optionsX, int u, int v, int width, String label)
		{
			this.speciesX = speciesX;
			this.optionsX = optionsX;
			this.u = u;
			this.v = v;
			this.width = width;
			this.label = label;
		}

		int x(boolean customizing) { return customizing ? optionsX : speciesX; }
		boolean visible(boolean customizing) { return x(customizing) >= 0; }
		boolean enabled(Appearance appearance)
		{
			return switch (this)
			{
				case SAVE, EXPORT -> false;
				case NEXT, RANDOM -> appearance.profile() != null;
				default -> true;
			};
		}
		boolean contains(boolean customizing, int x, int y)
		{
			return x >= x(customizing) && x < x(customizing) + width && y >= 210 && y < 228;
		}
	}
}
