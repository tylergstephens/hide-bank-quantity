package com.hidebankquantity;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

// Config group name kept as "hidebankquantity" so saved settings carry over after the rename
@ConfigGroup(HideBankQuantityConfig.GROUP)
public interface HideBankQuantityConfig extends Config
{
	String GROUP = "hidebankquantity";

	@ConfigItem(
		keyName = "hideBank",
		name = "Hide in bank",
		description = "Hide the quantity numbers on items in the bank",
		position = 0
	)
	default boolean hideBank()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hideInventory",
		name = "Hide in inventory",
		description = "Hide the quantity numbers on items in your inventory, including the inventory shown beside the bank",
		position = 1
	)
	default boolean hideInventory()
	{
		return true;
	}

	@ConfigItem(
		keyName = "onlyListedItems",
		name = "Only listed items",
		description = "Only hide the quantity on the items listed below. When off, every item has its quantity hidden.",
		position = 2
	)
	default boolean onlyListedItems()
	{
		return false;
	}

	@ConfigItem(
		keyName = "itemList",
		name = "Items",
		description = "Comma-separated item names to hide the quantity on. Supports * wildcards, e.g. 'Coins, *rune, Shark'",
		position = 3
	)
	default String itemList()
	{
		return "";
	}
}
