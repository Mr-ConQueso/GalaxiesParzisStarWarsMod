package dev.pswg.gadgets.signals;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class SignalMenu extends AbstractContainerMenu
{
	private final InteractionHand hand;
	private final boolean reader;
	private final ItemStack device;
	private final ItemStack chip;

	public SignalMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer)
	{
		this(id, inventory, buffer.readEnum(InteractionHand.class), buffer.readBoolean());
	}

	private SignalMenu(int id, Inventory inventory, InteractionHand hand, boolean reader)
	{
		super(SignalGadgets.MENU.get(), id);
		this.hand = hand;
		this.reader = reader;
		device = inventory.player.getItemInHand(hand);
		chip = inventory.player.getItemInHand(SignalGadgets.other(hand));
		if (reader)
		{
			int chipSlot = hand == InteractionHand.MAIN_HAND ? Inventory.SLOT_OFFHAND : inventory.selected;
			// Sync the chip through the open menu without giving the screen a movable slot.
			addSlot(new Slot(inventory, chipSlot, 0, 0)
			{
				@Override public boolean isActive() { return false; }
				@Override public boolean mayPickup(Player player) { return false; }
				@Override public boolean mayPlace(ItemStack stack) { return false; }
			});
		}
	}

	static void open(ServerPlayer player, InteractionHand hand, boolean reader)
	{
		var title = Component.translatable(reader ? "item.pswg.commtech_reader" : "item.pswg.c1_personal_commlink");
		player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new SignalMenu(id, inventory, hand, reader), title),
				buffer -> {
					buffer.writeEnum(hand);
					buffer.writeBoolean(reader);
				});
		if (!reader)
			Radio.sendContacts(player);
	}

	public boolean reader() { return reader; }

	public SignalGadgets.Recording recording(Player player)
	{
		var held = player.getItemInHand(SignalGadgets.other(hand));
		return held.is(SignalGadgets.CHIP.get()) ? held.get(SignalGadgets.RECORDING.get()) : null;
	}

	@Override
	public boolean clickMenuButton(Player player, int action)
	{
		if (!reader || action != 0 || !stillValid(player) || player.level().isClientSide)
			return false;
		var chipHand = SignalGadgets.other(hand);
		var recording = recording(player);
		if (player.getItemInHand(chipHand) != chip || recording == null || recording.decoded())
			return false;
		SignalGadgets.editOne(player, chipHand, stack -> stack.set(SignalGadgets.RECORDING.get(),
				new SignalGadgets.Recording(recording.signature(), true)));
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

	@Override
	public boolean stillValid(Player player)
	{
		var held = player.getItemInHand(hand);
		return SignalGadgets.canUse(player) && held == device && held.is(reader ? SignalGadgets.READER.get() : SignalGadgets.COMMLINK.get());
	}
}
