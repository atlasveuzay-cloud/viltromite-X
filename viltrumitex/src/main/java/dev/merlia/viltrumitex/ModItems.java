package dev.merlia.viltrumitex;

import java.util.List;
import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

/**
 * The two costumes are ordinary armor sets (helmet, chestplate, leggings, boots).
 * The Omni-Man chestplate also carries the cape: it uses the elytra "wings" render layer.
 */
public final class ModItems {
	private static final TagKey<Item> REPAIRS = TagKey.create(Registries.ITEM, ViltrumiteX.id("repairs_costumes"));

	private static ArmorMaterial material(String asset) {
		return new ArmorMaterial(
				15,
				Map.of(ArmorType.HELMET, 2, ArmorType.CHESTPLATE, 6, ArmorType.LEGGINGS, 5, ArmorType.BOOTS, 2),
				10,
				SoundEvents.ARMOR_EQUIP_IRON,
				0.0F,
				0.0F,
				REPAIRS,
				ResourceKey.create(EquipmentAssets.ROOT_ID, ViltrumiteX.id(asset))
		);
	}

	private static final ArmorMaterial OMNI_MATERIAL = material("omni");
	private static final ArmorMaterial INVINCIBLE_MATERIAL = material("invincible");

	public static final Item OMNI_HELMET = register("omni_helmet",
			new Item.Properties().humanoidArmor(OMNI_MATERIAL, ArmorType.HELMET));
	// GLIDER is what makes the game draw the cape (the elytra-style "wings" layer).
	public static final Item OMNI_CHESTPLATE = register("omni_chestplate",
			new Item.Properties().humanoidArmor(OMNI_MATERIAL, ArmorType.CHESTPLATE).component(DataComponents.GLIDER, Unit.INSTANCE));
	public static final Item OMNI_LEGGINGS = register("omni_leggings",
			new Item.Properties().humanoidArmor(OMNI_MATERIAL, ArmorType.LEGGINGS));
	public static final Item OMNI_BOOTS = register("omni_boots",
			new Item.Properties().humanoidArmor(OMNI_MATERIAL, ArmorType.BOOTS));

	public static final Item INVINCIBLE_HELMET = register("invincible_helmet",
			new Item.Properties().humanoidArmor(INVINCIBLE_MATERIAL, ArmorType.HELMET));
	public static final Item INVINCIBLE_CHESTPLATE = register("invincible_chestplate",
			new Item.Properties().humanoidArmor(INVINCIBLE_MATERIAL, ArmorType.CHESTPLATE));
	public static final Item INVINCIBLE_LEGGINGS = register("invincible_leggings",
			new Item.Properties().humanoidArmor(INVINCIBLE_MATERIAL, ArmorType.LEGGINGS));
	public static final Item INVINCIBLE_BOOTS = register("invincible_boots",
			new Item.Properties().humanoidArmor(INVINCIBLE_MATERIAL, ArmorType.BOOTS));

	/** Order: head, chest, legs, feet. */
	public static final List<Item> OMNI = List.of(OMNI_HELMET, OMNI_CHESTPLATE, OMNI_LEGGINGS, OMNI_BOOTS);
	public static final List<Item> INVINCIBLE = List.of(INVINCIBLE_HELMET, INVINCIBLE_CHESTPLATE, INVINCIBLE_LEGGINGS, INVINCIBLE_BOOTS);

	public static boolean isCostume(Item item) {
		return OMNI.contains(item) || INVINCIBLE.contains(item);
	}

	private static Item register(String name, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ViltrumiteX.id(name));
		Item item = new Item(properties.setId(key));
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}

	public static void initialize() {
		// Touching the class registers the items.
	}
}
