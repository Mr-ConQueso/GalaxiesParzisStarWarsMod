package dev.pswg.gadgets.signals.client;

import dev.pswg.gadgets.signals.Radio;
import dev.pswg.gadgets.signals.SignalMenu;
import dev.pswg.gadgets.signals.SignalNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.UUID;

final class SignalScreen extends AbstractContainerScreen<SignalMenu>
{
	private List<Radio.Contact> contacts = List.of();
	private Radio.Contact invitation;
	private int selected;
	private EditBox message;
	private Button decode;
	private Button previous;
	private Button next;
	private Button send;
	private Button ping;
	private Button remove;
	private Button accept;

	SignalScreen(SignalMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageWidth = 240;
		imageHeight = menu.reader() ? 130 : 176;
	}

	@Override
	protected void init()
	{
		String draft = message == null ? "" : message.getValue();
		super.init();
		if (menu.reader())
		{
			decode = button("decode", 12, 96, 216, () -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0));
			return;
		}

		previous = button("previous", 12, 32, 24, () -> cycle(-1));
		next = button("next", 204, 32, 24, () -> cycle(1));
		message = new EditBox(font, leftPos + 12, topPos + 62, 216, 18, label("message"));
		message.setMaxLength(SignalNetwork.MAX_TEXT);
		message.setHint(label("message"));
		message.setValue(draft);
		addRenderableWidget(message);
		send = button("send", 12, 88, 68, () -> {
			action(SignalNetwork.Operation.TEXT, contactId(), message.getValue());
			message.setValue("");
		});
		ping = button("share", 86, 88, 68, () -> action(SignalNetwork.Operation.PING, contactId(), ""));
		remove = button("remove", 160, 88, 68, () -> action(SignalNetwork.Operation.REMOVE, contactId(), ""));
		button("save_waypoint", 12, 116, 105, () -> action(SignalNetwork.Operation.SAVE_WAYPOINT, SignalNetwork.NO_CONTACT, ""));
		button("clear_waypoint", 123, 116, 105, () -> action(SignalNetwork.Operation.CLEAR_WAYPOINT, SignalNetwork.NO_CONTACT, ""));
		accept = button("accept", 12, 144, 216, () -> {
			if (invitation != null)
				action(SignalNetwork.Operation.ACCEPT, invitation.id(), "");
		});
	}

	void contacts(SignalNetwork.Contacts update)
	{
		var current = contactId();
		contacts = update.entries();
		invitation = update.invite().orElse(null);
		selected = 0;
		for (int index = 0; index < contacts.size(); index++)
			if (contacts.get(index).id().equals(current))
				selected = index;
	}

	private UUID contactId()
	{
		return contacts.isEmpty() ? SignalNetwork.NO_CONTACT : contacts.get(selected).id();
	}

	private void cycle(int direction)
	{
		if (!contacts.isEmpty())
			selected = Math.floorMod(selected + direction, contacts.size());
	}

	private void action(SignalNetwork.Operation operation, UUID contact, String text)
	{
		PacketDistributor.sendToServer(new SignalNetwork.Action(menu.containerId, operation, contact, text));
	}

	private Button button(String key, int x, int y, int width, Runnable action)
	{
		return addRenderableWidget(Button.builder(label(key), button -> action.run())
				.bounds(leftPos + x, topPos + y, width, 20).build());
	}

	private static Component label(String key) { return Component.translatable("screen.pswg.signals." + key); }

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		if (menu.reader())
		{
			var recording = menu.recording(minecraft.player);
			decode.active = recording != null && !recording.decoded();
		}
		else
		{
			previous.active = next.active = contacts.size() > 1;
			ping.active = remove.active = !contacts.isEmpty();
			send.active = !contacts.isEmpty() && !message.getValue().isBlank();
			accept.visible = invitation != null;
			if (invitation != null)
				accept.setMessage(Component.translatable("screen.pswg.signals.accept_from", invitation.name()));
		}
		super.render(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF151D23);
		graphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xFF73959F);
		graphics.fill(leftPos + 1, topPos + 23, leftPos + imageWidth - 1, topPos + 24, 0xFF49616B);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		graphics.drawString(font, title, 12, 9, 0xFFF0F7F9, false);
		if (menu.reader())
		{
			var recording = menu.recording(minecraft.player);
			if (recording != null && recording.decoded())
			{
				graphics.drawString(font, recording.title(), 12, 35, 0xFFBCDDE6, false);
				graphics.drawWordWrap(font, label(recording.signature().cache() ? "imperial_body" : "creature_body"), 12, 52, 216, 0xFFF0F7F9);
			}
			else
				graphics.drawWordWrap(font, label(recording == null ? "insert_chip" : "encoded"), 12, 37, 216, 0xFFF0F7F9);
		}
		else
		{
			var contact = contacts.isEmpty() ? label("no_contacts") : Component.literal(contacts.get(selected).name());
			graphics.drawCenteredString(font, contact, imageWidth / 2, 38, 0xFFBCDDE6);
			if (invitation == null && contacts.isEmpty())
				graphics.drawCenteredString(font, label("pair_hint"), imageWidth / 2, 151, 0xFFBCDDE6);
		}
	}
}
