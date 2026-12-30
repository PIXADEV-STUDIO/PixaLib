package com.example.shop;

import pl.pixadev.pixalib.config.YamlNode;

/**
 * @param item  a material or the id of a custom item, e.g. "nexo:ruby"
 * @param price in emeralds
 */
record Offer(String name, String item, int amount, int price) {

	static Offer read(String name, YamlNode node) {
		final Offer offer = new Offer(name, ShopSettings.item(node, "Item"), node.integer("Amount"), node.integer("Price"));

		if (offer.amount < 1 || offer.amount > 64)
			throw node.invalid("Amount", "must be from 1 to 64");

		if (offer.price < 1)
			throw node.invalid("Price", "must be at least 1");

		return offer;
	}
}
