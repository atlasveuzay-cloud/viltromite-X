package dev.merlia.viltrumitex;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * All the superpower logic. It runs on the SERVER only, so every ability works in
 * singleplayer and multiplayer and all other players see the particles and hear the sounds.
 */
public final class PowerManager {
	// Action ids sent by the client
	public static final int TOGGLE = 0;
	public static final int FLIGHT = 1;
	public static final int PUNCH = 2;
	public static final int SLAM = 3;
	public static final int SPEED = 4;
	public static final int COSTUME_OMNI = 10;
	public static final int COSTUME_INVINCIBLE = 11;
	public static final int COSTUME_NONE = 12;

	private static final float FLY_SPEED = 0.45F;
	private static final float VANILLA_FLY_SPEED = 0.05F;
	private static final int PUNCH_COOLDOWN = 10;
	private static final int SLAM_COOLDOWN = 30;
	private static final double SLAM_RADIUS = 9.0;

	private static final class State {
		boolean powers;
		boolean flight;
		boolean speed;
		int slamPhase; // 0 = none, 1 = leaping up, 2 = diving down
		int slamTicks;
		long punchReady;
		long slamReady;
		Vec3 lastPos;
	}

	private static final Map<UUID, State> STATES = new HashMap<>();

	// Vanilla sound ids reused as sound effects (no extra files needed).
	private static final SoundEvent SND_ON = vanilla("block.beacon.activate");
	private static final SoundEvent SND_OFF = vanilla("block.beacon.deactivate");
	private static final SoundEvent SND_FLY = vanilla("entity.firework_rocket.launch");
	private static final SoundEvent SND_WIND = vanilla("entity.breeze.wind_burst");
	private static final SoundEvent SND_EXPLODE = vanilla("entity.generic.explode");
	private static final SoundEvent SND_PUNCH = vanilla("entity.player.attack.knockback");
	private static final SoundEvent SND_WHIFF = vanilla("entity.player.attack.sweep");
	private static final SoundEvent SND_SMASH = vanilla("item.mace.smash_ground_heavy");
	private static final SoundEvent SND_THUNDER = vanilla("entity.lightning_bolt.thunder");
	private static final SoundEvent SND_EQUIP = vanilla("item.armor.equip_netherite");

	private PowerManager() {
	}

	private static SoundEvent vanilla(String path) {
		return SoundEvent.createVariableRangeEvent(Identifier.parse("minecraft:" + path));
	}

	// ------------------------------------------------------------------ entry points

	public static void handleAction(ServerPlayer p, int action) {
		if (p.isSpectator()) {
			return;
		}

		if (action >= COSTUME_OMNI) {
			equipCostume(p, action);
			return;
		}

		State s = STATES.computeIfAbsent(p.getUUID(), k -> new State());

		if (action == TOGGLE) {
			if (s.powers) {
				disable(p, s);
			} else {
				enable(p, s);
			}
			return;
		}

		if (!s.powers) {
			msg(p, "msg.viltrumitex.powers_off");
			return;
		}

		switch (action) {
			case FLIGHT -> toggleFlight(p, s);
			case PUNCH -> punch(p, s);
			case SLAM -> slam(p, s);
			case SPEED -> toggleSpeed(p, s);
			default -> {
			}
		}
	}

	public static void forget(ServerPlayer p) {
		STATES.remove(p.getUUID());
	}

	/** Used after respawn: make sure a new player body carries no leftovers. */
	public static void hardReset(ServerPlayer p) {
		State s = new State();
		stopFlight(p, s);
		passives(p, false);
		speedModifier(p, false);
	}

	// ------------------------------------------------------------------ on / off

	private static void enable(ServerPlayer p, State s) {
		s.powers = true;
		passives(p, true);
		p.setHealth(p.getMaxHealth());
		msg(p, "msg.viltrumitex.powers_on");

		if (p.level() instanceof ServerLevel level) {
			Vec3 c = p.position();
			sound(level, c, SND_ON, 1.4F, 1.2F);
			sound(level, c, SND_THUNDER, 0.6F, 1.6F);
			ring(level, c, 2.5, 24, 0.15);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 1.0, c.z, 60, 0.6, 0.9, 0.6, 0.4);
		}
	}

	private static void disable(ServerPlayer p, State s) {
		stopFlight(p, s);
		s.speed = false;
		speedModifier(p, false);
		s.slamPhase = 0;
		passives(p, false);
		p.removeEffect(MobEffects.RESISTANCE);
		if (p.getHealth() > p.getMaxHealth()) {
			p.setHealth(p.getMaxHealth());
		}
		s.powers = false;
		msg(p, "msg.viltrumitex.powers_disabled");

		if (p.level() instanceof ServerLevel level) {
			sound(level, p.position(), SND_OFF, 1.2F, 1.0F);
		}
	}

	/** Strength, durability, mining speed, jump height. */
	private static void passives(ServerPlayer p, boolean on) {
		mod(p, Attributes.ATTACK_DAMAGE, "strength_damage", 14.0, AttributeModifier.Operation.ADD_VALUE, on);
		mod(p, Attributes.ATTACK_KNOCKBACK, "strength_knockback", 2.0, AttributeModifier.Operation.ADD_VALUE, on);
		mod(p, Attributes.BLOCK_BREAK_SPEED, "strength_mining", 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
		mod(p, Attributes.JUMP_STRENGTH, "strength_jump", 0.8, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
		mod(p, Attributes.STEP_HEIGHT, "strength_step", 0.6, AttributeModifier.Operation.ADD_VALUE, on);
		mod(p, Attributes.MAX_HEALTH, "durability_health", 20.0, AttributeModifier.Operation.ADD_VALUE, on);
		mod(p, Attributes.ARMOR, "durability_armor", 20.0, AttributeModifier.Operation.ADD_VALUE, on);
		mod(p, Attributes.KNOCKBACK_RESISTANCE, "durability_knockback", 1.0, AttributeModifier.Operation.ADD_VALUE, on);
	}

	private static void speedModifier(ServerPlayer p, boolean on) {
		mod(p, Attributes.MOVEMENT_SPEED, "super_speed", 3.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, on);
	}

	private static void mod(ServerPlayer p, Holder<Attribute> attribute, String name, double amount,
			AttributeModifier.Operation operation, boolean on) {
		AttributeInstance instance = p.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		Identifier id = ViltrumiteX.id(name);
		instance.removeModifier(id);
		if (on) {
			instance.addTransientModifier(new AttributeModifier(id, amount, operation));
		}
	}

	// ------------------------------------------------------------------ R: flight

	private static void toggleFlight(ServerPlayer p, State s) {
		Abilities abilities = p.getAbilities();
		// If flight is "on" but we landed, R takes off again; otherwise it switches flight off.
		if (s.flight && abilities.flying) {
			stopFlight(p, s);
			msg(p, "msg.viltrumitex.flight_off");
		} else {
			startFlight(p, s);
			msg(p, "msg.viltrumitex.flight_on");
		}
	}

	private static void startFlight(ServerPlayer p, State s) {
		Abilities abilities = p.getAbilities();
		abilities.mayfly = true;
		abilities.flying = true;
		abilities.setFlyingSpeed(FLY_SPEED);
		p.onUpdateAbilities();
		s.flight = true;

		if (p.onGround()) {
			launch(p, new Vec3(0, 0.7, 0));
		}
		if (p.level() instanceof ServerLevel level) {
			Vec3 c = p.position();
			sound(level, c, SND_FLY, 1.5F, 0.8F);
			level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.1, c.z, 40, 0.5, 0.1, 0.5, 0.15);
			level.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + 0.5, c.z, 25, 0.3, 0.3, 0.3, 0.1);
		}
	}

	private static void stopFlight(ServerPlayer p, State s) {
		Abilities abilities = p.getAbilities();
		s.flight = false;
		abilities.setFlyingSpeed(VANILLA_FLY_SPEED);
		if (!p.isCreative() && !p.isSpectator()) {
			abilities.mayfly = false;
			abilities.flying = false;
		}
		p.onUpdateAbilities();
	}

	// ------------------------------------------------------------------ Z: speed

	private static void toggleSpeed(ServerPlayer p, State s) {
		s.speed = !s.speed;
		speedModifier(p, s.speed);
		msg(p, s.speed ? "msg.viltrumitex.speed_on" : "msg.viltrumitex.speed_off");
		if (p.level() instanceof ServerLevel level) {
			sound(level, p.position(), SND_WIND, 1.2F, s.speed ? 1.4F : 0.8F);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 0.9, p.getZ(), 30, 0.4, 0.8, 0.4, 0.3);
		}
	}

	// ------------------------------------------------------------------ F: super punch

	private static void punch(ServerPlayer p, State s) {
		if (!(p.level() instanceof ServerLevel level)) {
			return;
		}
		long now = level.getGameTime();
		if (now < s.punchReady) {
			return;
		}
		s.punchReady = now + PUNCH_COOLDOWN;
		p.swing(InteractionHand.MAIN_HAND, true);

		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getLookAngle();
		double reach = 5.0;
		Vec3 end = eye.add(look.scale(reach));
		AABB box = p.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);

		LivingEntity best = null;
		Vec3 bestHit = null;
		double bestDist = Double.MAX_VALUE;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x.isAlive() && !x.isSpectator())) {
			Optional<Vec3> hit = e.getBoundingBox().inflate(0.3).clip(eye, end);
			if (hit.isPresent()) {
				double d = eye.distanceToSqr(hit.get());
				if (d < bestDist) {
					bestDist = d;
					best = e;
					bestHit = hit.get();
				}
			}
		}

		if (best == null) {
			sound(level, p.position(), SND_WHIFF, 1.0F, 0.7F);
			Vec3 at = eye.add(look.scale(2.0));
			level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 8, 0.2, 0.2, 0.2, 0.05);
			return;
		}

		best.hurtServer(level, level.damageSources().playerAttack(p), 26.0F);
		Vec3 dir = new Vec3(look.x, 0, look.z);
		dir = dir.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : dir.normalize();
		launch(best, new Vec3(dir.x * 3.2, 0.75, dir.z * 3.2));

		sound(level, bestHit, SND_PUNCH, 1.6F, 0.7F);
		sound(level, bestHit, SND_EXPLODE, 1.0F, 1.4F);
		level.sendParticles(ParticleTypes.EXPLOSION, bestHit.x, bestHit.y, bestHit.z, 2, 0.2, 0.2, 0.2, 0.0);
		level.sendParticles(ParticleTypes.CRIT, bestHit.x, bestHit.y, bestHit.z, 30, 0.4, 0.4, 0.4, 0.6);
		level.sendParticles(ParticleTypes.SONIC_BOOM, bestHit.x, bestHit.y, bestHit.z, 1, 0, 0, 0, 0);
	}

	// ------------------------------------------------------------------ V: ground slam

	private static void slam(ServerPlayer p, State s) {
		if (!(p.level() instanceof ServerLevel level)) {
			return;
		}
		long now = level.getGameTime();
		if (s.slamPhase != 0 || now < s.slamReady) {
			return;
		}
		s.slamReady = now + SLAM_COOLDOWN;
		p.swing(InteractionHand.MAIN_HAND, true);

		if (p.onGround() && !p.getAbilities().flying) {
			// leap up first, then crash down
			s.slamPhase = 1;
			s.slamTicks = 0;
			launch(p, new Vec3(0, 1.3, 0));
			sound(level, p.position(), SND_FLY, 1.0F, 1.2F);
		} else {
			// already in the air: dive immediately
			startDive(p, s);
		}
	}

	private static void startDive(ServerPlayer p, State s) {
		s.slamPhase = 2;
		s.slamTicks = 0;
		launch(p, new Vec3(0, -3.0, 0));
		if (p.level() instanceof ServerLevel level) {
			sound(level, p.position(), SND_WIND, 1.5F, 0.6F);
		}
	}

	private static void tickSlam(ServerPlayer p, State s, ServerLevel level) {
		if (s.slamPhase == 0) {
			return;
		}
		s.slamTicks++;
		Vec3 pos = p.position();

		if (s.slamPhase == 1) {
			level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 3, 0.2, 0.1, 0.2, 0.05);
			if (s.slamTicks >= 12) {
				startDive(p, s);
			}
		} else {
			// keep pushing downward and leave a trail
			launch(p, new Vec3(0, -2.8, 0));
			level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y + 1.0, pos.z, 4, 0.25, 0.4, 0.25, 0.02);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y + 1.0, pos.z, 4, 0.3, 0.6, 0.3, 0.2);

			if (s.slamTicks > 3 && p.onGround()) {
				shockwave(p, level);
				s.slamPhase = 0;
			} else if (s.slamTicks > 200) {
				s.slamPhase = 0;
			}
		}
	}

	private static void shockwave(ServerPlayer p, ServerLevel level) {
		Vec3 c = p.position();
		sound(level, c, SND_EXPLODE, 2.5F, 0.55F);
		sound(level, c, SND_SMASH, 2.0F, 0.7F);

		level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.3, c.z, 8, 1.8, 0.2, 1.8, 0.0);
		level.sendParticles(ParticleTypes.SONIC_BOOM, c.x, c.y + 1.0, c.z, 1, 0, 0, 0, 0);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.2, c.z, 40, 2.5, 0.2, 2.5, 0.05);
		for (double r = 1.5; r <= SLAM_RADIUS; r += 1.5) {
			ring(level, c, r, (int) (r * 7), 0.06);
		}

		AABB area = p.getBoundingBox().inflate(SLAM_RADIUS, 3.0, SLAM_RADIUS);
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area, x -> x != p && x.isAlive() && !x.isSpectator());
		for (LivingEntity e : targets) {
			Vec3 away = e.position().subtract(c);
			double dist = Math.sqrt(away.x * away.x + away.z * away.z);
			if (dist > SLAM_RADIUS) {
				continue;
			}
			float damage = (float) (8.0 + 16.0 * (1.0 - dist / SLAM_RADIUS));
			e.hurtServer(level, level.damageSources().playerAttack(p), damage);

			Vec3 dir = dist < 0.01 ? new Vec3(0, 0, 1) : new Vec3(away.x / dist, 0, away.z / dist);
			double force = 1.0 + 1.2 * (1.0 - dist / SLAM_RADIUS);
			launch(e, new Vec3(dir.x * force, 0.9, dir.z * force));
		}
	}

	// ------------------------------------------------------------------ per-tick work

	public static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			State s = STATES.get(p.getUUID());
			if (s == null || !s.powers) {
				continue;
			}
			if (!(p.level() instanceof ServerLevel level)) {
				continue;
			}
			long now = level.getGameTime();

			// fall damage immunity
			p.resetFallDistance();

			// durability: invisible resistance effect on top of the armor/health bonuses
			if (now % 20 == 0) {
				p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 3, true, false, false));
			}

			Abilities abilities = p.getAbilities();
			if (s.flight && !abilities.mayfly) {
				// something reset our flight permission (e.g. gamemode change) -> restore it
				abilities.mayfly = true;
				abilities.setFlyingSpeed(FLY_SPEED);
				p.onUpdateAbilities();
			}
			if (s.flight && abilities.flying) {
				Vec3 back = p.getLookAngle().scale(-0.9);
				level.sendParticles(ParticleTypes.CLOUD, p.getX() + back.x, p.getY() + 0.9 + back.y, p.getZ() + back.z, 2, 0.15, 0.15, 0.15, 0.01);
				if (now % 3 == 0) {
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + back.x, p.getY() + 0.9 + back.y, p.getZ() + back.z, 2, 0.2, 0.2, 0.2, 0.15);
				}
				if (now % 20 == 0) {
					sound(level, p.position(), SND_WIND, 0.5F, 1.3F);
				}
			}

			if (s.speed && s.lastPos != null) {
				double dx = p.getX() - s.lastPos.x;
				double dz = p.getZ() - s.lastPos.z;
				if (dx * dx + dz * dz > 0.12) {
					level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 0.2, p.getZ(), 3, 0.2, 0.05, 0.2, 0.1);
					level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 1, 0.1, 0.0, 0.1, 0.01);
					if (now % 10 == 0) {
						sound(level, p.position(), SND_WHIFF, 0.4F, 1.6F);
					}
				}
			}

			tickSlam(p, s, level);
			s.lastPos = p.position();
		}
	}

	// ------------------------------------------------------------------ costumes

	private static void equipCostume(ServerPlayer p, int action) {
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		List<Item> set = action == COSTUME_OMNI ? ModItems.OMNI : action == COSTUME_INVINCIBLE ? ModItems.INVINCIBLE : null;

		for (int i = 0; i < slots.length; i++) {
			ItemStack old = p.getItemBySlot(slots[i]);
			if (!old.isEmpty() && !ModItems.isCostume(old.getItem())) {
				ItemStack copy = old.copy();
				if (!p.getInventory().add(copy)) {
					p.drop(copy, false);
				}
			}
			p.setItemSlot(slots[i], set == null ? ItemStack.EMPTY : new ItemStack(set.get(i)));
		}

		msg(p, set == null ? "msg.viltrumitex.costume_removed" : "msg.viltrumitex.costume_equipped");
		if (p.level() instanceof ServerLevel level) {
			Vec3 c = p.position();
			sound(level, c, SND_EQUIP, 1.2F, 1.0F);
			if (set != null) {
				level.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + 1.0, c.z, 40, 0.4, 0.8, 0.4, 0.15);
			}
		}
	}

	// ------------------------------------------------------------------ helpers

	/** Gives an entity a velocity and tells every client about it. */
	private static void launch(Entity e, Vec3 velocity) {
		e.setDeltaMovement(velocity);
		e.needsSync = true;
	}

	private static void ring(ServerLevel level, Vec3 c, double radius, int points, double speed) {
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2.0 * i / points;
			level.sendParticles(ParticleTypes.CLOUD, c.x + Math.cos(a) * radius, c.y + 0.15, c.z + Math.sin(a) * radius, 1, 0.05, 0.15, 0.05, speed);
			if (i % 3 == 0) {
				level.sendParticles(ParticleTypes.CRIT, c.x + Math.cos(a) * radius, c.y + 0.3, c.z + Math.sin(a) * radius, 2, 0.1, 0.3, 0.1, 0.3);
			}
		}
	}

	private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	private static void msg(ServerPlayer p, String key) {
		p.sendSystemMessage(Component.translatable(key));
	}
}
