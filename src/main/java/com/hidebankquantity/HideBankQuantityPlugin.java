package com.hidebankquantity;

import com.google.inject.Provides;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ScriptID;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.ItemQuantityMode;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Text;
import net.runelite.client.util.WildcardMatcher;

@Slf4j
@PluginDescriptor(
	name = "Hide Item Quantity",
	description = "Hides the quantity numbers on items in the bank and inventory so you can see the item icons",
	tags = {"bank", "inventory", "quantity", "stack", "count", "hide", "number"}
)
public class HideBankQuantityPlugin extends Plugin
{
	// Inventory containers whose item slots are drawn by [clientscript,inventory_drawitem]
	private static final int[] INVENTORY_CONTAINERS = {
		InterfaceID.Inventory.ITEMS,
		InterfaceID.Bankside.ITEMS
	};

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	@Inject
	private HideBankQuantityConfig config;

	private List<String> itemPatterns = Collections.emptyList();

	@Override
	protected void startUp()
	{
		parseItemList();
		clientThread.invokeLater(this::applyAll);
	}

	@Override
	protected void shutDown()
	{
		// Put the numbers back on anything currently on screen
		clientThread.invokeLater(this::restoreAll);
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		int scriptId = event.getScriptId();

		// The bank rebuilds its item widgets (and resets their quantity mode)
		// every time it opens, changes tabs, searches, or items change.
		if (scriptId == ScriptID.BANKMAIN_BUILD)
		{
			if (config.hideBank())
			{
				updateBank(true);
			}
		}
		// Each inventory slot is redrawn by this script whenever its item changes
		else if (scriptId == ScriptID.INVENTORY_DRAWITEM)
		{
			if (!config.hideInventory())
			{
				return;
			}

			Widget slot = client.getScriptActiveWidget();
			if (slot != null && isInventoryContainer(slot.getParentId()))
			{
				hideIfMatching(slot);
			}
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!HideBankQuantityConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}

		parseItemList();
		clientThread.invokeLater(() ->
		{
			// Restore everything first so items or areas that were turned off get their numbers back
			restoreAll();
			applyAll();
		});
	}

	private void applyAll()
	{
		if (config.hideBank())
		{
			updateBank(true);
		}
		if (config.hideInventory())
		{
			updateInventory(true);
		}
	}

	private void restoreAll()
	{
		updateBank(false);
		updateInventory(false);
	}

	private void updateBank(boolean hide)
	{
		Widget container = client.getWidget(InterfaceID.Bankmain.ITEMS);
		if (container == null)
		{
			return;
		}

		for (Widget item : itemSlots(container))
		{
			if (hide)
			{
				hideIfMatching(item);
			}
			else if (item.getItemId() > 0 && !item.isHidden())
			{
				// The bank shows a number on every item
				item.setItemQuantityMode(ItemQuantityMode.ALWAYS);
			}
		}
	}

	private void updateInventory(boolean hide)
	{
		for (int containerId : INVENTORY_CONTAINERS)
		{
			Widget container = client.getWidget(containerId);
			if (container == null)
			{
				continue;
			}

			for (Widget item : itemSlots(container))
			{
				if (hide)
				{
					hideIfMatching(item);
				}
				else if (item.getItemId() > 0)
				{
					// The inventory only shows numbers on stackable items
					item.setItemQuantityMode(ItemQuantityMode.STACKABLE);
				}
			}
		}
	}

	private void hideIfMatching(Widget item)
	{
		int itemId = item.getItemId();
		if (itemId <= 0 || item.isHidden())
		{
			return;
		}

		if (shouldHide(itemId))
		{
			item.setItemQuantityMode(ItemQuantityMode.NEVER);
		}
	}

	private static Widget[] itemSlots(Widget container)
	{
		Widget[] slots = container.getDynamicChildren();
		if (slots == null || slots.length == 0)
		{
			slots = container.getChildren();
		}
		return slots == null ? new Widget[0] : slots;
	}

	private static boolean isInventoryContainer(int widgetId)
	{
		for (int id : INVENTORY_CONTAINERS)
		{
			if (id == widgetId)
			{
				return true;
			}
		}
		return false;
	}

	private boolean shouldHide(int itemId)
	{
		if (!config.onlyListedItems())
		{
			return true;
		}

		// canonicalize so placeholders and noted items match their normal name
		String name = itemManager.getItemComposition(itemManager.canonicalize(itemId)).getName();
		for (String pattern : itemPatterns)
		{
			if (WildcardMatcher.matches(pattern, name))
			{
				return true;
			}
		}
		return false;
	}

	private void parseItemList()
	{
		itemPatterns = Text.fromCSV(config.itemList());
	}

	@Provides
	HideBankQuantityConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(HideBankQuantityConfig.class);
	}
}
