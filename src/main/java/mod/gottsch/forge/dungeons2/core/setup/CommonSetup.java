/*
 * This file is part of  Dungeons2.
 * Copyright (c) 2023 Mark Gottschling (gottsch)
 *
 * Dungeons2 is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Dungeons2 is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Dungeons2.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.dungeons2.core.setup;

import mod.gottsch.forge.dungeons2.Dungeons;
import mod.gottsch.forge.dungeons2.api.DungeonsApi;
import mod.gottsch.forge.dungeons2.core.config.Config;
import mod.gottsch.forge.dungeons2.core.entity.DungeonSpawnPlacements;
import mod.gottsch.forge.dungeons2.core.entity.DungeonsEntities;
import mod.gottsch.forge.dungeons2.core.entity.projectile.AnnihilationRay;
import mod.gottsch.forge.dungeons2.core.item.DungeonsItems;
import mod.gottsch.forge.dungeons2.core.enums.DungeonMotif;
import mod.gottsch.forge.dungeons2.core.world.structure.StructurePieces;
import mod.gottsch.forge.dungeons2.core.entity.ai.SlamRimCollapse;
import mod.gottsch.forge.gmm.core.entity.monster.mimic.BarrelMimic;
import mod.gottsch.forge.gmm.core.entity.monster.mimic.VanillaChestMimic;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.GroundSlamGoal;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import mod.gottsch.forge.gmm.core.entity.monster.AlligatorGar;
import mod.gottsch.forge.gmm.core.entity.monster.Leech;
import mod.gottsch.forge.gmm.core.entity.monster.BlackPudding;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Beholder;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.DeathTyrant;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Spectator;
import mod.gottsch.forge.gmm.core.entity.monster.Daemon;
import mod.gottsch.forge.gmm.core.entity.monster.GelatinousCube;
import mod.gottsch.forge.gmm.core.entity.monster.GrayOoze;
import mod.gottsch.forge.gmm.core.entity.monster.OchreJelly;
import mod.gottsch.forge.gmm.core.entity.monster.Minotaur;
import mod.gottsch.forge.gmm.core.entity.monster.Orc;
import mod.gottsch.forge.gmm.core.entity.monster.StoneColossus;
import mod.gottsch.forge.gmm.core.entity.monster.gargoyle.Gargoyle;
import mod.gottsch.forge.gmm.core.entity.monster.OrcShaman;
import mod.gottsch.forge.gmm.core.entity.monster.OrcWarlord;
import mod.gottsch.forge.gmm.core.entity.monster.construct.AnimatedArmor;
import mod.gottsch.forge.gmm.core.entity.monster.construct.AnimatedWeapon;
import mod.gottsch.forge.gmm.core.entity.monster.gargoyle.Margoyle;
import mod.gottsch.forge.gmm.core.entity.monster.ghoul.Ghoul;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.AcidSkeleton;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.BloodyBones;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.BurningSkeleton;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.ElectricSkeleton;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.IronSkeleton;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.MagmaSkeleton;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.SkeletonChampion;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.SkeletonWarrior;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.TaintedSkeleton;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.WingedSkeleton;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Bloater;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Bodak;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.GraveZombie;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Wight;
import mod.gottsch.forge.gmm.core.entity.projectile.BloaterArm;
import mod.gottsch.forge.gmm.core.entity.projectile.BoneShard;
import mod.gottsch.forge.gmm.core.entity.projectile.Rock;
import mod.gottsch.forge.gmm.core.entity.projectile.SpikeGrowthSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.WitheringGazeSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.ParalysisSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.DisintegrateSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.DisarmSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FireSpoutSpell;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import mod.gottsch.forge.gmm.core.entity.monster.Rat;
import mod.gottsch.forge.gmm.core.entity.monster.Kobold;
import mod.gottsch.forge.gmm.core.entity.projectile.SlingStone;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCockroach;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCentipede;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.FireBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.BombardierBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.Stirge;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.CarrionCrawler;
import mod.gottsch.forge.gmm.core.entity.monster.mage.BrownMage;
import mod.gottsch.forge.gmm.core.entity.monster.mage.RedMage;
import mod.gottsch.forge.gmm.core.entity.monster.mage.BlackMage;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MudMephit;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MagmaMephit;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.SmokeMephit;
import mod.gottsch.forge.gmm.core.entity.monster.canine.Hellhound;
import mod.gottsch.forge.gmm.core.entity.projectile.MagicMissileSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.ScorchingRaySpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FireballSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FirewallColumnSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.monster.plant.Shrieker;
import mod.gottsch.forge.gmm.core.entity.monster.plant.VioletFungus;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.util.Arrays;

/**
 * 
 * @author Mark Gottschling Jan 31, 2023
 *
 */
@Mod.EventBusSubscriber(modid = Dungeons.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CommonSetup {
	/**
	 * 
	 * @param event
	 */
	public static void common(final FMLCommonSetupEvent event) {
		// Advancement criteria (for the mood biomes). Vanilla's trigger map is a plain HashMap, so on the
		// main thread rather than from the (parallel) mod constructor; datapacks load after this.
		event.enqueueWork(mod.gottsch.forge.dungeons2.core.advancement.DungeonsTriggers::register);
		wireRangedAttacks();
		wireGroundSlam();
		// add mod specific logging
		Config.instance.addRollingFileAppender(Dungeons.MOD_ID);

		// Registration is the one thing about the mob-set spawner that
		// cannot be observed from inside the game: the block is invisible, so "registered and
		// working" and "block entity type missing" look identical, and a DeferredRegister holder
		// that never class-loads registers NOTHING with no error at all (see DungeonsBlockEntities,
		// and the rat and giant rat where the same trap ate the rats). This runs after registration is complete,
		// so it is the authoritative answer.
		//
		logRegistryPresence();

		// Register structure piece types. The STRUCTURE_PIECE registry is frozen
		// after bootstrap, so this must run on the synchronized work queue (Forge
		// unfreezes the vanilla registries there).
		event.enqueueWork(StructurePieces::register);

		Dungeons.LOGGER.info("common setup complete");
		Dungeons.LOGGER.debug("initializing dimensional generated registries");

		// register all motifs (doesn't have to be restricted to the enum's values)
		Arrays.stream(DungeonMotif.values()).sequential().forEach(DungeonsApi::registerMotif);


		// Block palettes are datapack-driven: one MotifConfig per motif, loaded by
		// Forge's datapack-registry machinery (see MotifConfigRegistries). Nothing to
		// register here -- the string->enum PatternRegistry indirection this used to
		// need went away with the block_provider system it served.
	}

	/**
	 * Attributes for the dungeon's mobs.
	 *
	 * <p>The rat uses GMM's own {@code createAttributes}; the giant rat has its own, because it is
	 * the same class registered at a different size (see {@link DungeonsEntities}).</p>
	 */

	/**
	 * Hands GMM's mobs the projectiles they throw.
	 *
	 * <h2>Without this, six mobs are quietly half-built</h2>
	 * <p>GMM leaves a {@code public static} hook null on each of them and guards every use with a
	 * null check, exactly as it leaves registration to the consumer. The consequence is not a crash
	 * and not a log line: the Orc walks up and punches instead of throwing, the Shaman never casts,
	 * Bloody Bones collapses without flinging anything. <strong>A mob registered and not wired here
	 * looks completely fine until you watch it fight.</strong></p>
	 *
	 * <p>Called from {@code common} rather than from a registry event because it reads
	 * {@code RegistryObject#get}, which is only safe once the registries are frozen.</p>
	 */
	/**
	 * Hands gmm's ground slam the two things a library cannot decide: what the blow IS, and what it
	 * does to the world.
	 *
	 * <p>Both are null in gmm and both fail quietly if left that way -- an unwired slam still knocks
	 * players about, it just deals generic mob damage and moves no blocks, which looks like a
	 * half-finished attack rather than a missing hook. Same shape as
	 * {@link #wireRangedAttacks()}.</p>
	 */
	private static void wireGroundSlam() {
		// A damage type of our own buys three things: a death message, correct attribution, and a
		// hook the Boots of Shock Absorption can test for without knowing what hit the player.
		GroundSlamGoal.damageSource = mob -> new DamageSource(
				mob.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
						.getHolderOrThrow(GROUND_SLAM_DAMAGE_TYPE), mob);
		GroundSlamGoal.blockEffect = SlamRimCollapse::collapse;
	}

	/** The slam's damage type, shipped at {@code data/dungeons2/damage_type/ground_slam.json}. */
	public static final ResourceKey<DamageType> GROUND_SLAM_DAMAGE_TYPE =
			ResourceKey.create(Registries.DAMAGE_TYPE,
					new ResourceLocation(Dungeons.MOD_ID, "ground_slam"));

	private static void wireRangedAttacks() {
		// The orc lobs a rock. The goal computes the spawn point (the orc's right hand); this
		// creates the projectile and gives it its ballistic arc.
		Orc.projectileLauncher = (shooter, target, x, y, z) -> {
			Rock rock = new Rock(DungeonsEntities.ROCK_ENTITY.get(), shooter.level());
			rock.setPos(x, y, z);
			rock.lobTo(shooter, target.getX(), target.getY(0.5D), target.getZ(), 0.8D);
			shooter.level().addFreshEntity(rock);
		};
		// The rock is drawn as a model now, so nothing in this mod shows this item. It stays so that
		// anything asking a Rock for its item gets a rock and not GMM's fire charge.
		Rock.itemSupplier = () -> DungeonsItems.ROCK_ITEM.get();

		Kobold.stoneLauncher = (kobold, target, x, y, z) ->
				SlingStone.sling(DungeonsEntities.SLING_STONE_ENTITY.get(), kobold, target, x, y, z);

		// Spike Growth's whole telegraph/chevron geometry lives in the spell's own static cast(),
		// so the launcher delegates and ignores the goal's computed spawn point.
		OrcShaman.spellCaster = (caster, target, x, y, z) ->
				SpikeGrowthSpell.cast(DungeonsEntities.SPIKE_GROWTH_SPELL_ENTITY.get(), caster, target);

		// The bodak's gaze is an ordinary direct-damage bolt, so unlike Spike Growth it is aimed
		// here rather than by the spell.
		WitheringGazeSpell.itemSupplier = () -> DungeonsItems.WITHERING_GAZE_SPELL_ITEM.get();
		CastSpellGoal.SpellLauncher witheringGazeLauncher = (caster, target, x, y, z) -> {
			WitheringGazeSpell spell = new WitheringGazeSpell(
					DungeonsEntities.WITHERING_GAZE_SPELL_ENTITY.get(), caster.level());
			spell.init(caster, target.getX() - x, target.getY(0.5D) - y, target.getZ() - z);
			spell.setPos(x, y, z);
			caster.level().addFreshEntity(spell);
		};
		Bodak.spellCaster = witheringGazeLauncher;

		// Beholder/DeathTyrant's real kit, ported from Dungeon Denizens -- GMM's Beholderkin owns no
		// concrete spell (spellCaster is nullable, and left unassigned would leave both mobs biting
		// only, with none of a beholder's signature gaze attacks -- see Beholder#registerGoals).
		//
		// Their in-flight ART (2026-09-10). Until now all four fell back to GMM's fire charge, which
		// made the shield rule unreadable: magic orbs go through an ordinary shield and fire does not,
		// and a player cannot learn that when everything looks like fire. The textures are Dungeon
		// Denizens' own, moved into GMM -- see DungeonsItems.PARALYSIS_SPELL_ITEM. Fire Spout keeps the
		// fire charge on purpose: it is fire.
		ParalysisSpell.itemSupplier = () -> DungeonsItems.PARALYSIS_SPELL_ITEM.get();
		HarmSpell.itemSupplier = () -> DungeonsItems.HARM_SPELL_ITEM.get();
		DisintegrateSpell.itemSupplier = () -> DungeonsItems.DISINTEGRATE_SPELL_ITEM.get();
		DisarmSpell.itemSupplier = () -> DungeonsItems.DISARM_SPELL_ITEM.get();
		CastSpellGoal.SpellLauncher paralysisSpell = (caster, target, x, y, z) -> {
			ParalysisSpell spell = new ParalysisSpell(DungeonsEntities.PARALYSIS_SPELL_ENTITY.get(), caster.level());
			spell.init(caster, target.getX() - x, target.getY(0.5D) - y, target.getZ() - z);
			spell.setPos(x, y, z);
			caster.level().addFreshEntity(spell);
		};
		CastSpellGoal.SpellLauncher harmSpell = (caster, target, x, y, z) -> {
			HarmSpell spell = new HarmSpell(DungeonsEntities.HARM_SPELL_ENTITY.get(), caster.level());
			spell.init(caster, target.getX() - x, target.getY(0.5D) - y, target.getZ() - z);
			spell.setPos(x, y, z);
			caster.level().addFreshEntity(spell);
		};
		CastSpellGoal.SpellLauncher disintegrateSpell = (caster, target, x, y, z) -> {
			DisintegrateSpell spell = new DisintegrateSpell(DungeonsEntities.DISINTEGRATE_SPELL_ENTITY.get(), caster.level());
			spell.init(caster, target.getX() - x, target.getY(0.5D) - y, target.getZ() - z);
			spell.setPos(x, y, z);
			caster.level().addFreshEntity(spell);
		};
		CastSpellGoal.SpellLauncher disarmSpell = (caster, target, x, y, z) -> {
			DisarmSpell spell = new DisarmSpell(DungeonsEntities.DISARM_SPELL_ENTITY.get(), caster.level());
			spell.init(caster, target.getX() - x, target.getY(0.5D) - y, target.getZ() - z);
			spell.setPos(x, y, z);
			caster.level().addFreshEntity(spell);
		};

		// This mod's own spell, not ported: the annihilation ray (2026-09-10). A beam rather than a
		// bolt, and it burns through walls -- see AnnihilationRay. The goal's computed spawn point
		// is ignored; the beam leaves from the caster's eye, wherever that is each tick.
		//
		// This is only its LINE-OF-SIGHT half. CastSpellGoal charges only while the caster can see
		// its target, so from the pool the beam could never fire through a wall or out of a sealed
		// room. BeholderkinBeamEvent injects BeamBreachGoal for exactly those cases.
		CastSpellGoal.SpellLauncher annihilationRay = (caster, target, x, y, z) ->
				AnnihilationRay.fire(caster, AnnihilationRay.aimAt(caster, target),
						AnnihilationRay.Mode.STRIKE);

		// Weights match Dungeon Denizens exactly -- mostly paralysis, harm as the common follow-up,
		// disintegrate/disarm as rare escalations -- plus the beam at 2: the signature attack, so
		// more often than the escalations, never more than the paralysis it opens with.
		WeightedCollection<Integer, CastSpellGoal.SpellLauncher> beholderSpells = new WeightedCollection<>();
		beholderSpells.add(3, paralysisSpell);
		beholderSpells.add(2, harmSpell);
		beholderSpells.add(1, disintegrateSpell);
		beholderSpells.add(1, disarmSpell);
		beholderSpells.add(2, annihilationRay);
		Beholder.spellCaster = beholderSpells;
		// DeathTyrant casts one spell in Dungeon Denizens, and its hook is typed for ONE launcher, not
		// a pool. The beam made it two, so the launcher it is handed draws from a pool itself:
		// paralysis stays the reliable cast the wiki describes, the beam is the one in four.
		WeightedCollection<Integer, CastSpellGoal.SpellLauncher> deathTyrantSpells = new WeightedCollection<>();
		deathTyrantSpells.add(3, paralysisSpell);
		deathTyrantSpells.add(1, annihilationRay);
		DeathTyrant.spellCaster = (caster, target, x, y, z) ->
				deathTyrantSpells.next().cast(caster, target, x, y, z);
		// Spectator: the single Paralysis cast DeathTyrant had before the beam. It is a summon, not
		// a boss, and does not get the ray.
		Spectator.spellCaster = paralysisSpell;

		// The mages. Each glows in its spell's colour while it charges, throws from the hand rather
		// than the goal's own spawn point, and calls one kind of mephit.
		BrownMage.summonMobs = new WeightedCollection<>();
		BrownMage.summonMobs.add(1.0D, DungeonsEntities.MUD_MEPHIT_ENTITY.get());
		BrownMage.spellCaster = new WeightedCollection<>();
		BrownMage.spellCaster.add(1, CastSpellGoal.telegraphed(MagicMissileSpell.COLOR, (caster, target, x, y, z) ->
				MagicMissileSpell.cast(DungeonsEntities.MAGIC_MISSILE_SPELL_ENTITY.get(), caster, target)));

		RedMage.summonMobs = new WeightedCollection<>();
		RedMage.summonMobs.add(1.0D, DungeonsEntities.MAGMA_MEPHIT_ENTITY.get());
		RedMage.spellCaster = new WeightedCollection<>();
		RedMage.spellCaster.add(3, CastSpellGoal.telegraphed(ScorchingRaySpell.COLOR, (caster, target, x, y, z) ->
				ScorchingRaySpell.cast(DungeonsEntities.SCORCHING_RAY_SPELL_ENTITY.get(), caster, target)));
		RedMage.spellCaster.add(2, CastSpellGoal.telegraphed(FireballSpell.COLOR, (caster, target, x, y, z) ->
				FireballSpell.cast(DungeonsEntities.FIREBALL_SPELL_ENTITY.get(), caster, target)));
		RedMage.spellCaster.add(1, CastSpellGoal.telegraphed(FirewallColumnSpell.COLOR, (caster, target, x, y, z) ->
				FirewallColumnSpell.cast(DungeonsEntities.FIREWALL_SPELL_ENTITY.get(), caster, target)));

		BlackMage.summonMobs = new WeightedCollection<>();
		BlackMage.summonMobs.add(1.0D, DungeonsEntities.SMOKE_MEPHIT_ENTITY.get());
		BlackMage.spellCaster = new WeightedCollection<>();
		BlackMage.spellCaster.add(3, CastSpellGoal.telegraphed(HarmSpell.COLOR, (caster, target, x, y, z) ->
				GMMHurtingProjectile.launch(new HarmSpell(DungeonsEntities.HARM_SPELL_ENTITY.get(), caster.level()), caster, target)));
		BlackMage.spellCaster.add(2, CastSpellGoal.telegraphed(ParalysisSpell.COLOR, (caster, target, x, y, z) ->
				GMMHurtingProjectile.launch(new ParalysisSpell(DungeonsEntities.PARALYSIS_SPELL_ENTITY.get(), caster.level()), caster, target)));
		BlackMage.spellCaster.add(1, CastSpellGoal.telegraphed(DisintegrateSpell.COLOR, (caster, target, x, y, z) ->
				GMMHurtingProjectile.launch(new DisintegrateSpell(DungeonsEntities.DISINTEGRATE_SPELL_ENTITY.get(), caster.level()), caster, target)));

		// Daemon's fire-spout: a DIFFERENT shape than CastSpellGoal.SpellLauncher (Daemon.
		// FireSpoutLauncher takes both the origin AND the target point, since DaemonShootSpellsGoal
		// walks the arc itself rather than aiming a single bolt) -- GMM owns no concrete projectile
		// for it either.
		Daemon.fireSpoutLauncher = (daemon, x, y, z, x2, y2, z2) -> {
			FireSpoutSpell spell = new FireSpoutSpell(DungeonsEntities.FIRESPOUT_SPELL_ENTITY.get(), daemon.level());
			spell.init(daemon, x, y, z, x2, y2, z2);
			daemon.level().addFreshEntity(spell);
		};

		// Beholder/DeathTyrant's minion pools, ported from Dungeon Denizens -- weights match exactly,
		// with vanilla Zombie standing in for Headless (not pulled into this roster): Headless is
		// itself flavoured as "a zombie about 20% better", so a plain zombie is the direct substitute
		// rather than a different mob entirely.
		//
		// Deliberate: NOT DD's weights any more: zombie 60 -> 30, spectator 20 -> 40. At DD's
		// 20 of 140 the Spectator was one summon in seven -- about six minutes of fighting in sight
		// before one appeared -- and a summon is its ONLY route into the game (see
		// MobSpawnExclusionTest.EXEMPT). Now 40 of 130, about one in three. The zombie is the one
		// that gave way: it is a stand-in for Headless anyway, and the least interesting draw here.
		WeightedCollection<Double, EntityType<? extends Mob>> beholderMobs = new WeightedCollection<>();
		beholderMobs.add(30D, EntityType.ZOMBIE);
		beholderMobs.add(40D, DungeonsEntities.ORC_ENTITY.get());
		beholderMobs.add(40D, DungeonsEntities.SPECTATOR_ENTITY.get());
		beholderMobs.add(20D, EntityType.BLAZE);
		Beholder.summonMobs = beholderMobs;
		Beholder.summonDaemon = DungeonsEntities.DAEMON_ENTITY.get();

		// The Orc Warlord's horn. Same contract as the two above, and the same silent failure: left
		// null the goal is never added and the chief never calls anyone.
		//
		// His own warband, weighted 3:1 toward the rank-and-file orc so reinforcements read as
		// TROOPS rather than as a second boss wave. The shaman is in at 25% for texture -- one
		// caster among three grunts changes where the player has to stand, where four identical
		// melee orcs would just be more of the same body.
		//
		// Nothing else: a summoned mob the ORC_WARLORD_RALLY_ALLIES tag does not name would arrive
		// and then be excluded from the rally, which is the one combination that makes the chief
		// look broken rather than dangerous.
		WeightedCollection<Double, EntityType<? extends Mob>> warlordMobs = new WeightedCollection<>();
		warlordMobs.add(75D, DungeonsEntities.ORC_ENTITY.get());
		warlordMobs.add(25D, DungeonsEntities.ORC_SHAMAN_ENTITY.get());
		OrcWarlord.summonMobs = warlordMobs;

		WeightedCollection<Double, EntityType<? extends Mob>> deathTyrantMobs = new WeightedCollection<>();
		deathTyrantMobs.add(20D, EntityType.ZOMBIE);
		deathTyrantMobs.add(20D, EntityType.HUSK);
		deathTyrantMobs.add(20D, EntityType.SKELETON);
		deathTyrantMobs.add(60D, DungeonsEntities.SKELETON_WARRIOR_ENTITY.get());
		DeathTyrant.summonMobs = deathTyrantMobs;
		DeathTyrant.summonDaemon = DungeonsEntities.DAEMON_ENTITY.get();

		// Bone shrapnel: the tainted skeleton throws it, and Bloody Bones flings its own limbs as
		// the same projectile when it collapses to a skull.
		TaintedSkeleton.shardFactory = (shooter, level) ->
				new BoneShard(DungeonsEntities.BONE_SHARD_ENTITY.get(), shooter, level);
		BloodyBones.shardFactory = (shooter, level) ->
				new BoneShard(DungeonsEntities.BONE_SHARD_ENTITY.get(), shooter, level);
		// The bloater ruptures into real zombie arms rather than bone.
		Bloater.armFactory = (shooter, level) ->
				new BloaterArm(DungeonsEntities.BLOATER_ARM_ENTITY.get(), shooter, level);
	}

	@SubscribeEvent
	public static void onAttributeCreate(EntityAttributeCreationEvent event) {
		event.put(DungeonsEntities.RAT_ENTITY.get(), Rat.createAttributes().build());
		event.put(DungeonsEntities.GIANT_RAT_ENTITY.get(),
				DungeonsEntities.createGiantRatAttributes().build());
		event.put(DungeonsEntities.SHRIEKER_ENTITY.get(), Shrieker.createAttributes().build());
		event.put(DungeonsEntities.VIOLET_FUNGUS_ENTITY.get(), VioletFungus.createAttributes().build());
		// The GMM roster (2026-08-31). Every one of these uses GMM's own createAttributes: unlike
		// the giant rat, none of them is the same class registered at a different size, so there is
		// nothing here for this mod to override.
		event.put(DungeonsEntities.SKELETON_WARRIOR_ENTITY.get(), SkeletonWarrior.createAttributes().build());
		event.put(DungeonsEntities.WINGED_SKELETON_ENTITY.get(), WingedSkeleton.createAttributes().build());
		event.put(DungeonsEntities.IRON_SKELETON_ENTITY.get(), IronSkeleton.createAttributes().build());
		event.put(DungeonsEntities.MAGMA_SKELETON_ENTITY.get(), MagmaSkeleton.createAttributes().build());
		event.put(DungeonsEntities.TAINTED_SKELETON_ENTITY.get(), TaintedSkeleton.createAttributes().build());
		event.put(DungeonsEntities.ACID_SKELETON_ENTITY.get(), AcidSkeleton.createAttributes().build());
		event.put(DungeonsEntities.ELECTRIC_SKELETON_ENTITY.get(), ElectricSkeleton.createAttributes().build());
		event.put(DungeonsEntities.BURNING_SKELETON_ENTITY.get(), BurningSkeleton.createAttributes().build());
		event.put(DungeonsEntities.BLOODY_BONES_ENTITY.get(), BloodyBones.createAttributes().build());
		event.put(DungeonsEntities.SKELETON_CHAMPION_ENTITY.get(), SkeletonChampion.createAttributes().build());
		event.put(DungeonsEntities.BLOATER_ENTITY.get(), Bloater.createAttributes().build());
		event.put(DungeonsEntities.GRAVE_ZOMBIE_ENTITY.get(), GraveZombie.createAttributes().build());
		event.put(DungeonsEntities.WIGHT_ENTITY.get(), Wight.createAttributes().build());
		event.put(DungeonsEntities.BODAK_ENTITY.get(), Bodak.createAttributes().build());
		event.put(DungeonsEntities.GHOUL_ENTITY.get(), Ghoul.createAttributes().build());
		event.put(DungeonsEntities.GELATINOUS_CUBE_ENTITY.get(), GelatinousCube.createAttributes().build());
		event.put(DungeonsEntities.OCHRE_JELLY_ENTITY.get(), OchreJelly.createAttributes().build());
		event.put(DungeonsEntities.GRAY_OOZE_ENTITY.get(), GrayOoze.createAttributes().build());
		event.put(DungeonsEntities.BLACK_PUDDING_ENTITY.get(), BlackPudding.createAttributes().build());
		event.put(DungeonsEntities.STONE_COLOSSUS_ENTITY.get(), StoneColossus.createAttributes().build());
		event.put(DungeonsEntities.GARGOYLE_ENTITY.get(), Gargoyle.createAttributes().build());
		event.put(DungeonsEntities.ANIMATED_ARMOR_ENTITY.get(), AnimatedArmor.createAttributes().build());
		event.put(DungeonsEntities.VANILLA_CHEST_MIMIC_ENTITY.get(), VanillaChestMimic.createAttributes().build());
		event.put(DungeonsEntities.BARREL_MIMIC_ENTITY.get(), BarrelMimic.createAttributes().build());
		event.put(DungeonsEntities.ANIMATED_WEAPON_ENTITY.get(), AnimatedWeapon.createAttributes().build());
		event.put(DungeonsEntities.MARGOYLE_ENTITY.get(), Margoyle.createAttributes().build());
		event.put(DungeonsEntities.ORC_ENTITY.get(), Orc.createAttributes().build());
		event.put(DungeonsEntities.MINOTAUR_ENTITY.get(), Minotaur.createAttributes().build());
		event.put(DungeonsEntities.ORC_SHAMAN_ENTITY.get(), OrcShaman.createAttributes().build());
		event.put(DungeonsEntities.KOBOLD_ENTITY.get(), Kobold.createAttributes().build());
		event.put(DungeonsEntities.GIANT_COCKROACH_ENTITY.get(), GiantCockroach.createAttributes().build());
		event.put(DungeonsEntities.GIANT_CENTIPEDE_ENTITY.get(), GiantCentipede.createAttributes().build());
		event.put(DungeonsEntities.GIANT_BEETLE_ENTITY.get(), GiantBeetle.createAttributes().build());
		event.put(DungeonsEntities.FIRE_BEETLE_ENTITY.get(), FireBeetle.createAttributes().build());
		event.put(DungeonsEntities.BOMBARDIER_BEETLE_ENTITY.get(), BombardierBeetle.createAttributes().build());
		event.put(DungeonsEntities.STIRGE_ENTITY.get(), Stirge.createAttributes().build());
		event.put(DungeonsEntities.CARRION_CRAWLER_ENTITY.get(), CarrionCrawler.createAttributes().build());
		event.put(DungeonsEntities.BROWN_MAGE_ENTITY.get(), BrownMage.createAttributes().build());
		event.put(DungeonsEntities.RED_MAGE_ENTITY.get(), RedMage.createAttributes().build());
		event.put(DungeonsEntities.BLACK_MAGE_ENTITY.get(), BlackMage.createAttributes().build());
		event.put(DungeonsEntities.MUD_MEPHIT_ENTITY.get(), MudMephit.createAttributes().build());
		event.put(DungeonsEntities.MAGMA_MEPHIT_ENTITY.get(), MagmaMephit.createAttributes().build());
		event.put(DungeonsEntities.SMOKE_MEPHIT_ENTITY.get(), SmokeMephit.createAttributes().build());
		event.put(DungeonsEntities.HELLHOUND_ENTITY.get(), Hellhound.createAttributes().build());
		event.put(DungeonsEntities.ORC_WARLORD_ENTITY.get(), OrcWarlord.createAttributes().build());
		event.put(DungeonsEntities.ALLIGATOR_GAR_ENTITY.get(), AlligatorGar.createAttributes().build());
		// One class, two sizes -- but GMM ships the giant's attributes itself, unlike the giant rat's.
		event.put(DungeonsEntities.LEECH_ENTITY.get(), Leech.createAttributes().build());
		event.put(DungeonsEntities.GIANT_LEECH_ENTITY.get(), Leech.createGiantAttributes().build());
		// prepareAttributes, not createAttributes -- Beholderkin's own naming (Mob.createMobAttributes
		// rather than Monster.createMonsterAttributes underneath, since it is not a PathfinderMob).
		event.put(DungeonsEntities.BEHOLDER_ENTITY.get(), Beholder.prepareAttributes().build());
		event.put(DungeonsEntities.DEATH_TYRANT_ENTITY.get(), DeathTyrant.prepareAttributes().build());
		event.put(DungeonsEntities.SPECTATOR_ENTITY.get(), Spectator.prepareAttributes().build());
		// Daemon extends GMMMonster, not Beholderkin -- createAttributes, not prepareAttributes.
		event.put(DungeonsEntities.DAEMON_ENTITY.get(), Daemon.createAttributes().build());
	}

	/**
	 * Where a rat is <em>allowed</em> to stand if something spawns one &mdash; not what causes one to
	 * spawn.
	 *
	 * <p>These two are separate mechanisms and it is easy to conflate them: this event only says
	 * "on the ground, at a position the heightmap agrees is solid, subject to the usual mob rules".
	 * What actually makes rats appear in a dungeon is the structure's {@code spawn_overrides}
	 *, which is still empty &mdash; so as of this commit the rats exist, render and can
	 * be spawn-egged, but nothing spawns them naturally.</p>
	 *
	 * <p>{@code Mob::checkMobSpawnRules} rather than the monster variant, matching the other GMM
	 * consumers: the monster rules add a light-level test, and a structure-scoped spawn should be
	 * governed by the structure, not by whether the player happens to have lit the room.</p>
	 */
	@SubscribeEvent
	public static void onRegisterSpawnPlacements(SpawnPlacementRegisterEvent event) {
		event.register(DungeonsEntities.RAT_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GIANT_RAT_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// Registered for the same reason the rats' are -- this says where one is ALLOWED to stand,
		// not what spawns one. Nothing spawns these naturally: the weathering pass places them
		// directly (FungusGrowth), which bypasses spawn placement entirely. The registration still
		// earns its keep for a spawn egg and for /summon.
		event.register(DungeonsEntities.SHRIEKER_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.VIOLET_FUNGUS_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);

		// The GMM roster. ON_GROUND for everything that walks; the Winged Skeleton is the one
		// flyer, and NO_RESTRICTIONS is what lets it be placed in the air rather than only on a
		// solid block it would then have to leave.
		// Mob::checkMobSpawnRules throughout, for the reason given above: a structure-scoped
		// spawn should be governed by the structure and not by whether the room is lit.
		event.register(DungeonsEntities.SKELETON_WARRIOR_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.WINGED_SKELETON_ENTITY.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.IRON_SKELETON_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// The two fire-immune skeletons may also stand on lava -- see DungeonSpawnPlacements.
		event.register(DungeonsEntities.MAGMA_SKELETON_ENTITY.get(), DungeonSpawnPlacements.ON_GROUND_OR_LAVA,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.TAINTED_SKELETON_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.ACID_SKELETON_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.ELECTRIC_SKELETON_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BURNING_SKELETON_ENTITY.get(), DungeonSpawnPlacements.ON_GROUND_OR_LAVA,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BLOODY_BONES_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.SKELETON_CHAMPION_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BLOATER_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GRAVE_ZOMBIE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.WIGHT_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BODAK_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// NO_RESTRICTIONS, like the Winged Skeleton -- both hover rather than stand on solid ground.
		event.register(DungeonsEntities.BEHOLDER_ENTITY.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.DEATH_TYRANT_ENTITY.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.SPECTATOR_ENTITY.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// ON_GROUND, unlike the Beholder-kin above -- Daemon is a GMMMonster (walks), not a FlyingMob.
		event.register(DungeonsEntities.DAEMON_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GHOUL_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GELATINOUS_CUBE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.OCHRE_JELLY_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GRAY_OOZE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BLACK_PUDDING_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// Registered like the mini-bosses, and for the stronger version of their reason: nothing
		// spawns a mimic ambiently or from a mob set -- it appears only where a container
		// would have been. A placement rule is still what a spawn EGG goes through, and an egg is
		// the only way to look at one without generating a dungeon.
		event.register(DungeonsEntities.VANILLA_CHEST_MIMIC_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BARREL_MIMIC_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.ANIMATED_ARMOR_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// NO_RESTRICTIONS, like the Winged Skeleton and the Beholder-kin -- the animated weapon
		// hovers rather than stands, so requiring a solid block under it would only place it
		// somewhere it immediately leaves.
		event.register(DungeonsEntities.ANIMATED_WEAPON_ENTITY.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.MARGOYLE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.ORC_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// Registered like the other mini-bosses even though nothing spawns it ambiently -- same
		// reasoning as the block below.
		event.register(DungeonsEntities.MINOTAUR_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// Registered like the other mini-bosses even though nothing spawns it ambiently:
		// MiniBossAnchorEvent restricts it by registry id, and a placement rule is what a
		// spawn EGG and the spawner marker both go through.
		event.register(DungeonsEntities.ORC_WARLORD_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.ORC_SHAMAN_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);

		// The mages and mephits: placement is what the spawner, the egg and a summons all go through.
		event.register(DungeonsEntities.BROWN_MAGE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.RED_MAGE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BLACK_MAGE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.MUD_MEPHIT_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.MAGMA_MEPHIT_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.SMOKE_MEPHIT_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.HELLHOUND_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);

		event.register(DungeonsEntities.KOBOLD_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// The stirge flies but is placed on the ground: it finds its own roost above wherever it lands.
		event.register(DungeonsEntities.GIANT_COCKROACH_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GIANT_CENTIPEDE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GIANT_BEETLE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.FIRE_BEETLE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.BOMBARDIER_BEETLE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.STIRGE_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.CARRION_CRAWLER_ENTITY.get(), SpawnPlacements.Type.ON_GROUND,
				Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);

		// The gar is the one water mob, so it is the one exception to both defaults above. IN_WATER
		// rather than ON_GROUND (vanilla's own placement type checks the block IS water), and
		// OCEAN_FLOOR rather than MOTION_BLOCKING_NO_LEAVES -- the latter heightmap stops at the water
		// SURFACE, so a gar placed against it would be asked to stand on top of the pool.
		event.register(DungeonsEntities.ALLIGATOR_GAR_ENTITY.get(), SpawnPlacements.Type.IN_WATER,
				Heightmap.Types.OCEAN_FLOOR, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		// The leeches are water mobs too, for the same reasons.
		event.register(DungeonsEntities.LEECH_ENTITY.get(), SpawnPlacements.Type.IN_WATER,
				Heightmap.Types.OCEAN_FLOOR, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
		event.register(DungeonsEntities.GIANT_LEECH_ENTITY.get(), SpawnPlacements.Type.IN_WATER,
				Heightmap.Types.OCEAN_FLOOR, Mob::checkMobSpawnRules,
				SpawnPlacementRegisterEvent.Operation.OR);
	}

	/**
	 * Reports whether the mob-set spawner's block, its block entity type and its marker are actually in the game's
	 * registries, at debug level.
	 */
	private static void logRegistryPresence() {
		java.util.List<String> report = new java.util.ArrayList<>();
		for (String name : java.util.List.of("mob_set_spawner", "spawner_marker")) {
			net.minecraft.resources.ResourceLocation id =
					new net.minecraft.resources.ResourceLocation(Dungeons.MOD_ID, name);
			report.add(name + ": block="
					+ net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(id));
		}
		net.minecraft.resources.ResourceLocation spawner =
				new net.minecraft.resources.ResourceLocation(Dungeons.MOD_ID, "mob_set_spawner");
		report.add("mob_set_spawner: blockEntityType="
				+ net.minecraftforge.registries.ForgeRegistries.BLOCK_ENTITY_TYPES.containsKey(spawner));
		Dungeons.LOGGER.debug("[D2-REGISTRY] {}", String.join("  |  ", report));
	}
}
