#!/usr/bin/env python3
"""Writes every 0.1 jutsu and rare-ability JSON plus their English names, from the table below.
Balance lives in the JSON (datapack); this table is only the source those files are written from.
Usage: python3 tools/data/gen_jutsu.py"""
import json, os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources')
DATA = os.path.join(ROOT, 'data', 'shinobipath', 'shinobipath')
LANG = os.path.join(ROOT, 'assets', 'shinobipath', 'lang', 'en_us.json')
BASE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'lang_base.json')

# 1.1.8 balance pass: homing volleys that out-damaged everything else at their rank per point of chakra (2.5x+ the
# median, all shots landing) come down toward the pack
BALANCE = {'fox_fire': 0.72, 'acid_bubbles': 0.75, 'will_o_wisp': 0.75, 'laser_circus': 0.75, 'iron_sand_drizzle': 0.8,
           'lava_spit': 0.75, 'clay_spiders': 0.75, 'exploding_clay_birds': 0.85}

# 1.2.0 balance pass. Measured as damage per point of chakra and per second of cooldown against the median of the same
# rank: these were the ones still 2.5x or more above it (or, for the Kage sage arts, 4x to 15x).
BALANCE.update({'finger_bullets': 0.8, 'ice_senbon': 0.8})
COST_120 = {'truth_orbs': 60, 'sage_rasengan': 55, 'six_rasengan': 80, 'asura_path': 80}
COOLDOWN_120 = {'truth_orbs': 240, 'lava_spit': 300, 'clay_spiders': 220, 'vacuum_blade': 120}

# 1.1.6: dedicated cast clips for families that shared the generic ones
ANIM_OVERRIDE = {
    **{j: 'eye_focus' for j in ['amaterasu', 'kamui', 'kotoamatsukami', 'tsukuyomi', 'tomoe_genjutsu', 'sharingan', 'sharingan_copy', 'byakugan', 'jogan_sight']},
    **{j: 'shadow_kneel' for j in ['shadow_bind', 'shadow_neck_bind', 'shadow_stitching']},
    **{j: 'mind_frame' for j in ['mind_transfer', 'mind_clone_switch', 'mind_disturbance']},
    **{j: 'kneel_palm' for j in ['summoning', 'impure_world', 'earth_wall', 'mud_wall_rampart', 'four_pillar_house', 'deep_forest']},
    **{j: 'beast_roar' for j in ['chomei_cloak', 'gyuki_cloak', 'isobu_cloak', 'kokuo_cloak', 'kurama_cloak', 'matatabi_cloak', 'saiken_cloak',
                                 'shukaku_cloak', 'son_goku_cloak', 'curse_mark_2']},
    **{j: 'gate_burst' for j in ['eight_gates', 'gates_4_6', 'gate_7', 'gate_8']},
    **{j: 'gentle_strike' for j in ['sixty_four_palms', 'twin_lion_fists', 'vacuum_palm']},
    **{j: 'clay_toss' for j in ['clay_spiders', 'exploding_clay_birds', 'c3']},
    **{j: 'gust_sweep' for j in ['great_breakthrough', 'wing_gust', 'scale_powder']},
    'morning_peacock': 'peacock_flurry', 'daytime_tiger': 'tiger_fist', 'chakra_scalpel': 'slash_wide',
}


def J(id, name, category, rank, executor, input, chakra, cooldown, signs, anim, hold=None, novice=None, master=None,
      signless=9, per_s=0, charge=0, requires=None, params=None, tags=(), sounds=None, pvp=None, desc='', version='0.1'):
    d = {'id': id, 'category': category, 'rank': rank, 'version': version}
    if requires: d['requires'] = requires
    d['signs'] = list(signs)
    n = len(signs)
    d['sign_novice_t'] = novice if novice is not None else max(8, 4 * n)
    d['sign_master_t'] = master if master is not None else max(2, n)
    if signless != 9: d['signless_tier'] = signless
    d['input'] = input
    if charge: d['charge_t'] = charge
    d['chakra'] = COST_120.get(id, chakra)
    if per_s: d['chakra_per_s'] = per_s
    d['cooldown_t'] = COOLDOWN_120.get(id, cooldown)
    d['executor'] = executor
    if params:
        params = dict(params)
        k = BALANCE.get(id)
        if k:
            for key in ('damage', 'damage_master'):
                if key in params: params[key] = round(params[key] * k, 1)
        d['params'] = params
    if tags: d['tags'] = list(tags)
    d['anim'] = {'cast': ANIM_OVERRIDE.get(id, anim), **({'hold': hold} if hold else {})}
    d['vfx'] = id
    d['sounds'] = sounds or {}
    if pvp: d['pvp'] = pvp
    return d, name, desc

S = lambda cast='', travel='', impact='': {k: v for k, v in (('cast', cast), ('travel', travel), ('impact', impact)) if v}
FIRE = S('minecraft:entity.blaze.shoot', 'minecraft:block.fire.ambient', 'minecraft:entity.generic.explode')
WIND = S('minecraft:entity.breeze.shoot', 'minecraft:entity.breeze.wind_burst', 'minecraft:entity.breeze.wind_burst')
BOLT = S('minecraft:entity.lightning_bolt.thunder', 'minecraft:block.beacon.ambient', 'minecraft:entity.lightning_bolt.impact')
WATER = S('minecraft:entity.player.splash.high_speed', 'minecraft:block.water.ambient', 'minecraft:entity.generic.splash')
EARTH = S('minecraft:block.rooted_dirt.break', 'minecraft:block.gravel.step', 'minecraft:block.stone.break')
PUFF = S('minecraft:entity.firework_rocket.blast', '', 'minecraft:entity.firework_rocket.blast')

JUTSU = [
    # ---------------------------------------------------------------- Academy and non-elemental
    J('clone_jutsu', 'Clone Jutsu', 'none', 'academy', 'clone', 'instant', 10, 120, ['ram', 'snake', 'tiger'], 'seal_release',
      params={'count': 2, 'count_master': 4, 'life_t': 200, 'life_t_master': 320}, sounds=PUFF,
      desc='Illusory copies that draw mob attention. They vanish when hit.'),
    J('transformation', 'Transformation', 'none', 'academy', 'transformation', 'toggle', 10, 60, ['dog', 'boar', 'ram'], 'seal_release',
      per_s=1, params={'range': 16}, sounds=PUFF, desc='Take the look of the creature you aim at. Breaks when you are hit or you attack.'),
    J('shadow_clone', 'Shadow Clone', 'none', 'genin', 'shadow_clone', 'instant', 40, 300, ['cross'], 'seal_release', novice=10, master=2,
      params={'count': 1, 'count_master': 4, 'life_t': 600, 'life_t_master': 900, 'damage': 4.0, 'damage_master': 6.0}, sounds=PUFF,
      desc='Solid clones with one hit point that fight beside you. Their mastery XP comes back to you.'),
    J('rasengan', 'Rasengan', 'none', 'genin', 'rasengan', 'charge', 30, 160, [], 'orb_thrust', hold='orb_hold', signless=0, charge=30,
      requires={'control': 40}, tags=['melee'],
      params={'damage': 14.0, 'damage_master': 24.0, 'radius': 0.35, 'radius_master': 0.9, 'lunge': 1.1, 'knock': 2.2, 'knock_master': 3.4, 'grind_t': 8},
      sounds=S('minecraft:block.beacon.activate', 'minecraft:block.beacon.ambient', 'minecraft:entity.generic.explode'),
      desc='A spinning sphere of chakra driven into the target. Master tier: Big Ball Rasengan.'),
    J('chidori', 'Chidori', 'lightning', 'genin', 'chidori', 'charge', 35, 200, ['ox', 'hare', 'monkey'], 'chidori_lunge', hold='chidori_hold', charge=24,
      tags=['melee', 'pierce'],
      params={'damage': 16.0, 'damage_master': 26.0, 'dash': 9.0, 'dash_master': 13.0, 'pierce_blocks': 1, 'spear_len': 0.0, 'spear_len_master': 6.0},
      sounds=S('minecraft:entity.lightning_bolt.thunder', 'minecraft:block.beacon.ambient', 'minecraft:entity.lightning_bolt.impact'),
      desc='A lunge with a hand full of lightning that pierces blocks. Master tier: Chidori Spear.'),
    J('explosive_tag_formation', 'Explosive Tag Formation', 'none', 'genin', 'tag_formation', 'placed', 20, 200, ['ram'], 'throw_overhand',
      tags=['fuinjutsu'], params={'tags': 5, 'tags_master': 9, 'damage': 10.0, 'damage_master': 16.0, 'radius': 2.5, 'arm_t': 20},
      sounds=S('minecraft:item.book.page_turn', '', 'minecraft:entity.generic.explode'),
      desc='Throw a spread of paper tags that stick to the ground and blow when an enemy steps among them.'),
    # ---------------------------------------------------------------- taijutsu (Strong Fist)
    J('leaf_hurricane', 'Leaf Hurricane', 'taijutsu', 'genin', 'taijutsu', 'instant', 6, 80, [], 'spin_kick', signless=0, tags=['melee', 'strong_fist'],
      params={'move': 'hurricane', 'damage': 8.0, 'damage_master': 13.0, 'radius': 3.0, 'knock': 1.4},
      sounds=S('minecraft:entity.player.attack.sweep', '', 'minecraft:entity.player.attack.strong'), desc='A spinning kick that sweeps everyone around you.'),
    J('leaf_rising_wind', 'Leaf Rising Wind', 'taijutsu', 'genin', 'taijutsu', 'instant', 6, 100, [], 'rising_kick', signless=0, tags=['melee', 'strong_fist'],
      params={'move': 'rising', 'damage': 7.0, 'damage_master': 11.0, 'reach': 3.2, 'launch': 9.0},
      sounds=S('minecraft:entity.player.attack.strong', '', 'minecraft:entity.player.attack.knockback'), desc='A low kick that launches the target into the air.'),
    J('primary_lotus', 'Primary Lotus', 'taijutsu', 'genin', 'taijutsu', 'instant', 12, 400, [], 'lotus_slam', signless=0, tags=['melee', 'strong_fist'],
      params={'move': 'lotus', 'damage': 18.0, 'damage_master': 28.0, 'reach': 3.0, 'height': 10.0},
      sounds=S('minecraft:entity.player.attack.strong', 'minecraft:entity.breeze.wind_burst', 'minecraft:entity.generic.explode'),
      desc='Kick the target skyward, bind them and drive them headfirst into the ground.'),
    # ---------------------------------------------------------------- Fire
    J('great_fireball', 'Great Fireball', 'fire', 'genin', 'projectile', 'instant', 25, 120, ['snake', 'ram', 'monkey', 'boar', 'horse', 'tiger'], 'fire_breath',
      novice=24, master=6,
      params={'shape': 'fireball', 'speed': 0.55, 'radius': 1.4, 'radius_master': 2.6, 'damage': 12.0, 'damage_master': 20.0, 'blast': 3.0, 'blast_master': 5.0,
              'range': 32, 'ignite': 1, 'burn_t': 80}, sounds=FIRE, desc='A large, slow fireball that explodes and sets the area alight.'),
    J('phoenix_flower', 'Phoenix Flower', 'fire', 'genin', 'volley', 'instant', 30, 160, ['rat', 'tiger', 'dog', 'ox', 'hare', 'tiger'], 'fire_breath',
      novice=22, master=6,
      params={'shape': 'ember', 'count': 5, 'count_master': 8, 'speed': 0.9, 'radius': 0.45, 'damage': 4.5, 'damage_master': 7.0, 'blast': 1.2,
              'spread': 22, 'home': 0.10, 'range': 36, 'ignite': 1, 'burn_t': 60, 'interval_t': 2},
      sounds=FIRE, desc='A spread of small homing fireballs.'),
    J('dragon_flame', 'Dragon Flame', 'fire', 'chunin', 'breath', 'channel', 10, 200, ['snake', 'dragon', 'hare', 'tiger'], 'fire_breath', hold='fire_stream',
      per_s=12, novice=18, master=4,
      params={'shape': 'stream', 'length': 12.0, 'length_master': 18.0, 'width': 1.2, 'width_master': 2.0, 'damage': 2.2, 'damage_master': 3.6,
              'hit_every_t': 4, 'max_t': 100, 'ignite': 1, 'burn_t': 60}, sounds=FIRE, desc='A sustained stream of fire breathed at your target.'),
    J('great_fire_annihilation', 'Great Fire Annihilation', 'fire', 'jonin', 'breath', 'instant', 70, 400, ['snake', 'horse', 'ram', 'tiger'], 'fire_breath',
      novice=22, master=6,
      params={'shape': 'sea', 'length': 16.0, 'length_master': 22.0, 'width': 9.0, 'width_master': 14.0, 'damage': 4.0, 'damage_master': 6.5,
              'hit_every_t': 5, 'max_t': 50, 'ignite': 1, 'burn_t': 100}, sounds=FIRE, desc='A wide wave of flame that floods the area in front of you.'),
    J('majestic_destroyer_flame', 'Majestic Destroyer Flame', 'fire', 'kage', 'breath', 'instant', 160, 1200, ['tiger', 'ox', 'snake', 'dragon', 'tiger'],
      'fire_breath', novice=24, master=6,
      params={'shape': 'sea', 'length': 28.0, 'length_master': 38.0, 'width': 18.0, 'width_master': 26.0, 'damage': 7.0, 'damage_master': 11.0,
              'hit_every_t': 5, 'max_t': 70, 'ignite': 1, 'burn_t': 140, 'giant': 1}, sounds=FIRE, pvp={'damage_mult': 0.36},
      desc='A massive cone of fire that burns everything ahead of you.'),
    # ---------------------------------------------------------------- Wind
    J('great_breakthrough', 'Great Breakthrough', 'wind', 'genin', 'gust', 'instant', 20, 100, ['tiger', 'ox', 'dog', 'hare', 'snake'], 'palm_push',
      novice=20, master=5,
      params={'length': 12.0, 'length_master': 18.0, 'width': 5.0, 'width_master': 8.0, 'damage': 5.0, 'damage_master': 8.0, 'knock': 2.2,
              'knock_master': 3.2, 'clear_projectiles': 1}, sounds=WIND, desc='A blast of wind that throws back everything in front of you and clears projectiles.'),
    J('vacuum_blade', 'Vacuum Blade', 'wind', 'chunin', 'projectile', 'instant', 25, 80, ['ram', 'boar', 'tiger'], 'slash_wide', novice=12, master=3,
      tags=['pierce'],
      params={'shape': 'crescent', 'speed': 1.8, 'radius': 1.6, 'radius_master': 2.6, 'damage': 11.0, 'damage_master': 17.0, 'blast': 0,
              'range': 34, 'pierce': 1, 'cut_plants': 1}, sounds=WIND, desc='A fast blade of compressed air that cuts through everything in its line.'),
    J('wind_chakra_blade', 'Wind Chakra Blade', 'wind', 'chunin', 'blade_aura', 'toggle', 15, 60, ['tiger'], 'seal_release', per_s=2, novice=6, master=2,
      params={'reach': 1.5, 'reach_master': 2.5, 'bonus': 3.0, 'bonus_master': 6.0, 'hit_cost': 2.0}, sounds=WIND,
      desc='Wind chakra flows along your weapon or hand: longer reach and sharper hits.'),
    J('vacuum_sphere_barrage', 'Vacuum Sphere Barrage', 'wind', 'jonin', 'volley', 'channel', 15, 300, ['tiger', 'horse', 'dog', 'bird'], 'fire_breath',
      hold='fire_stream', per_s=14, novice=16, master=4,
      params={'shape': 'air_bullet', 'count': 999, 'speed': 2.2, 'radius': 0.4, 'damage': 3.0, 'damage_master': 5.0, 'blast': 0.8, 'spread': 4,
              'home': 0, 'range': 36, 'interval_t': 2, 'max_t': 80}, sounds=WIND, desc='Rapid-fire bullets of compressed air.'),
    J('rasenshuriken', 'Rasenshuriken', 'wind', 'jonin', 'rasenshuriken', 'charge', 120, 600, [], 'throw_overhand', hold='orb_hold', signless=0, charge=40,
      requires={'mastery_tier': {'rasengan': 4}},
      params={'speed': 1.1, 'damage': 30.0, 'damage_master': 46.0, 'dome': 5.0, 'dome_master': 8.0, 'dome_t': 40, 'tick_damage': 2.5, 'range': 40,
              'self_damage': 6.0}, sounds=S('minecraft:block.beacon.power_select', 'minecraft:entity.breeze.idle_air', 'minecraft:entity.generic.explode'),
      desc='A thrown wind Rasengan that bursts into a dome of cutting blades. It hurts your arm below Adept.'),
    # ---------------------------------------------------------------- Lightning
    J('lightning_current', 'Lightning Current', 'lightning', 'genin', 'current', 'instant', 20, 140, ['tiger', 'ox', 'hare'], 'pulse_crouch', novice=12, master=3,
      params={'radius': 4.0, 'radius_master': 6.5, 'damage': 6.0, 'damage_master': 9.0, 'stun_t': 30, 'stun_t_master': 50, 'water_bonus': 1.5},
      sounds=BOLT, desc='A pulse of lightning around you that stuns. Stronger through water.'),
    J('lightning_hound', 'Lightning Hound', 'lightning', 'chunin', 'hound', 'instant', 35, 200, ['dog', 'ox', 'monkey'], 'palm_push', novice=12, master=3,
      params={'speed': 1.0, 'damage': 12.0, 'damage_master': 18.0, 'chain': 1, 'chain_master': 2, 'chain_range': 10, 'stun_t': 20, 'range': 40, 'turn': 0.25},
      sounds=BOLT, desc='A hound of lightning that runs down its target, then leaps to a second.'),
    J('lightning_armor', 'Lightning Armor', 'lightning', 'jonin', 'armor', 'toggle', 30, 200, ['ox', 'dragon', 'tiger'], 'power_flex', per_s=6, novice=12, master=3,
      params={'speed': 0.35, 'speed_master': 0.6, 'damage_bonus': 3.0, 'damage_bonus_master': 6.0, 'shock': 3.0, 'reduce': 0.2, 'reduce_master': 0.35},
      sounds=BOLT, desc='Lightning coats your body: speed, harder hits and a shock to anyone who strikes you.'),
    J('kirin', 'Kirin', 'lightning', 'kage', 'kirin', 'instant', 200, 1800, ['ox', 'dragon'], 'sky_call', novice=10, master=2,
      params={'damage': 40.0, 'damage_master': 60.0, 'radius': 6.0, 'radius_master': 9.0, 'range': 48, 'drop_t': 20, 'needs_storm': 1},
      sounds=BOLT, pvp={'damage_mult': 0.5}, desc='Call a lightning beast down from a storm onto your target. Needs rain or a thunderstorm.'),
    # ---------------------------------------------------------------- Water
    J('water_wall', 'Water Wall', 'water', 'genin', 'wall', 'instant', 25, 200, ['tiger', 'horse', 'dog'], 'pulse_crouch', novice=12, master=3,
      params={'shape': 'water_spiral', 'radius': 3.0, 'radius_master': 4.0, 'height': 4.0, 'life_t': 80, 'life_t_master': 140, 'knock': 1.0},
      sounds=WATER, desc='A spiral of water rises around you, blocking fire and projectiles.'),
    J('water_dragon', 'Water Dragon', 'water', 'chunin', 'dragon', 'instant', 55, 300,
      ['ox', 'monkey', 'hare', 'rat', 'boar', 'bird', 'ox', 'horse', 'bird', 'rat', 'tiger', 'dog'], 'dragon_release', novice=36, master=8,
      params={'element': 'water', 'speed': 0.9, 'length': 14, 'radius': 1.3, 'radius_master': 2.0, 'damage': 16.0, 'damage_master': 25.0, 'blast': 4.0,
              'range': 40, 'turn': 0.12, 'near_water_cost': 0.5, 'knock': 2.0}, sounds=WATER, desc='A great dragon of water that crashes into the target. Half cost near water.'),
    J('water_prison', 'Water Prison', 'water', 'chunin', 'prison', 'channel', 20, 400, ['ram', 'snake', 'monkey'], 'palm_push', hold='palm_hold', per_s=8,
      novice=12, master=3,
      params={'range': 8.0, 'damage': 1.0, 'damage_master': 2.0, 'hit_every_t': 20, 'max_t': 160, 'max_t_master': 280, 'radius': 1.2}, sounds=WATER,
      desc='Trap a target in a sphere of water for as long as you keep your hand in it.'),
    J('exploding_water_shockwave', 'Exploding Water Shockwave', 'water', 'jonin', 'shockwave', 'instant', 90, 600, ['tiger', 'rat', 'snake', 'horse'],
      'fire_breath', novice=18, master=4,
      params={'length': 16.0, 'length_master': 22.0, 'radius': 9.0, 'radius_master': 13.0, 'damage': 8.0, 'damage_master': 12.0, 'knock': 2.4,
              'water_t': 400, 'water_t_master': 600}, sounds=WATER, desc='Spew a flood that sweeps foes away and leaves temporary water you can fight on.'),
    J('water_shark_bomb', 'Water Shark Bomb', 'water', 'jonin', 'projectile', 'instant', 60, 260, ['tiger', 'ox', 'rat', 'hare'], 'dragon_release', novice=16,
      master=4,
      params={'shape': 'shark', 'speed': 1.0, 'radius': 1.2, 'radius_master': 1.8, 'damage': 18.0, 'damage_master': 27.0, 'blast': 3.5, 'range': 40,
              'home': 0.06, 'drain': 25.0, 'drain_master': 45.0, 'knock': 1.6}, sounds=WATER, desc='A shark of water that bites the target and drinks its chakra.'),
    # ---------------------------------------------------------------- Earth
    J('earth_wall', 'Earth Wall', 'earth', 'genin', 'earth_wall', 'placed', 25, 200, ['tiger', 'hare', 'boar', 'dog'], 'ground_slam', novice=16, master=4,
      params={'width': 7, 'width_master': 11, 'height': 4, 'height_master': 6, 'life_t': 400, 'life_t_master': 800, 'range': 10, 'rampart': 0},
      sounds=EARTH, desc='Raise a wall of earth from the ground where you aim.'),
    J('headhunter', 'Headhunter', 'earth', 'genin', 'headhunter', 'instant', 25, 200, ['rat', 'snake'], 'burrow', novice=8, master=2,
      params={'range': 14.0, 'range_master': 22.0, 'damage': 8.0, 'damage_master': 13.0, 'bury_t': 60, 'bury_t_master': 100, 'travel_t': 14},
      sounds=EARTH, desc='Sink into the ground, surface under your target and drag it in up to the neck.'),
    J('mud_wall_rampart', 'Mud Wall Rampart', 'earth', 'chunin', 'earth_wall', 'placed', 45, 400, ['snake', 'ox', 'dog'], 'ground_slam', novice=12, master=3,
      params={'width': 15, 'width_master': 21, 'height': 6, 'height_master': 9, 'life_t': 800, 'life_t_master': 1600, 'range': 12, 'rampart': 1,
              'harden_t': 60}, sounds=EARTH, desc='A long, tall rampart of mud that hardens into stone.'),
    J('earth_dragon_bullets', 'Earth Dragon Bullets', 'earth', 'chunin', 'volley', 'instant', 45, 260, ['tiger', 'ram', 'dragon'], 'ground_slam',
      novice=12, master=3,
      params={'shape': 'mud_bullet', 'count': 4, 'count_master': 7, 'speed': 1.2, 'radius': 0.6, 'damage': 7.0, 'damage_master': 11.0, 'blast': 1.6,
              'spread': 10, 'home': 0.04, 'range': 32, 'interval_t': 5, 'from_dragon': 1, 'magma_with_fire': 1}, sounds=EARTH,
      desc='An earth dragon head rises and spits mud bullets. With Fire, they turn to magma.'),
    J('light_weight_rock', 'Light Weight Rock', 'earth', 'jonin', 'light_rock', 'toggle', 20, 100, ['ram', 'dog'], 'seal_release', per_s=4, novice=8, master=2,
      params={'gravity': 0.25, 'speed': 0.25, 'heavy_damage': 4.0, 'heavy_damage_master': 8.0, 'crouch_heavy': 1}, sounds=EARTH,
      desc='Make yourself weightless to float and leap; sneak while landing a hit to make it crushing.'),
    # ---------------------------------------------------------------- 0.2 (Chunin Exams)
    J('body_flicker', 'Body Flicker', 'none', 'chunin', 'flicker', 'instant', 12, 50, ['tiger'], 'palm_push', novice=6, master=1, signless=3,
      params={'distance': 8.0, 'distance_master': 12.0}, sounds=S('minecraft:entity.breeze.jump', '', 'minecraft:entity.breeze.land'),
      version='0.2', desc='Vanish and reappear up to 12 blocks ahead in a blur.'),
    J('mystical_palm', 'Mystical Palm', 'medical', 'genin', 'heal', 'channel', 10, 100, ['snake', 'ram'], 'palm_push', hold='palm_hold', per_s=6,
      novice=8, master=2, requires={'control': 20},
      params={'reach': 4.0, 'heal': 1.0, 'heal_master': 2.0, 'every_t': 10, 'max_t': 200},
      sounds=S('minecraft:block.amethyst_block.chime', 'minecraft:block.beacon.ambient', ''), version='0.2',
      desc='Green healing chakra from your palms mends the ally you look at, or yourself.'),
    J('mist_servant', 'Demonic Illusion: Mist Servant', 'genjutsu', 'genin', 'mist_servant', 'instant', 25, 300, ['tiger', 'snake', 'boar'], 'seal_release',
      novice=12, master=3, params={'range': 16.0, 'count': 3, 'count_master': 5, 'life_t': 160, 'life_t_master': 240, 'radius': 10.0, 'confuse_t': 80},
      sounds=S('minecraft:block.amethyst_block.resonate', '', 'minecraft:entity.illusioner.mirror_move'), version='0.2',
      desc='Phantom attackers rise around your target. Mobs chase them; players are thrown off balance.'),
    J('eight_gates', 'Eight Gates: Gates 1 to 3', 'taijutsu', 'chunin', 'gates', 'toggle', 0, 400, [], 'power_flex', signless=0, tags=['strong_fist'],
      params={'speed': 0.2, 'damage': 0.2, 'hp_per_s': 0.5}, sounds=S('minecraft:entity.warden.heartbeat', 'minecraft:block.fire.ambient', ''),
      version='0.2', desc='Open the first three gates: 20% more speed and damage, at the cost of 0.5 HP a second. Unlocks Reverse Lotus.'),
    J('reverse_lotus', 'Reverse Lotus', 'taijutsu', 'chunin', 'reverse_lotus', 'instant', 0, 600, [], 'lotus_slam', signless=0, tags=['melee', 'strong_fist'],
      params={'damage': 26.0, 'damage_master': 40.0, 'reach': 3.0, 'height': 12.0, 'hits': 6, 'self_hp': 4.0},
      sounds=S('minecraft:entity.player.attack.strong', 'minecraft:entity.breeze.wind_burst', 'minecraft:entity.generic.explode'), version='0.2',
      desc='With the gates open: launch the target, strike it again and again in the air, then smash it down. Costs health.'),
]

RARE_JUTSU = [
    J('shadow_bind', 'Shadow Possession', 'rare', 'genin', 'shadow_bind', 'channel', 15, 240, ['rat'], 'point_forward', hold='palm_hold', per_s=6,
      novice=8, master=2, requires={'rare': 'shadow_possession', 'rare_stage': 1},
      params={'range': 12.0, 'range_master': 20.0, 'max_t': 120, 'max_t_master': 240, 'speed': 0.6}, pvp={'cc_cap_t': 40},
      sounds=S('minecraft:block.sculk.spread', '', 'minecraft:block.sculk_shrieker.shriek'), desc='Stretch your shadow along the ground; whoever it touches is frozen in place.'),
    J('shadow_neck_bind', 'Shadow Neck Bind', 'rare', 'chunin', 'shadow_neck_bind', 'channel', 20, 300, ['rat', 'snake'], 'point_forward', hold='palm_hold',
      per_s=8, novice=10, master=2, requires={'rare': 'shadow_possession', 'rare_stage': 2},
      params={'range': 14.0, 'damage': 2.0, 'damage_master': 3.5, 'hit_every_t': 10, 'max_t': 120}, pvp={'cc_cap_t': 40},
      sounds=S('minecraft:block.sculk.spread', '', 'minecraft:entity.player.hurt'), desc='Shadow hands climb the bound target and choke it.'),
    J('shadow_stitching', 'Shadow Stitching', 'rare', 'jonin', 'shadow_stitching', 'instant', 40, 300, ['rat', 'ram'], 'point_forward', novice=10, master=2,
      requires={'rare': 'shadow_possession', 'rare_stage': 3},
      params={'range': 16.0, 'targets': 4, 'targets_master': 7, 'damage': 9.0, 'damage_master': 14.0, 'root_t': 40}, tags=['pierce'],
      sounds=S('minecraft:block.sculk.spread', '', 'minecraft:entity.arrow.hit'), desc='Shadow needles burst from the ground and pierce several targets at once.'),
    J('mind_disturbance', 'Mind Disturbance', 'rare', 'genin', 'mind_disturbance', 'instant', 20, 300, ['ram'], 'point_forward', novice=8, master=2,
      requires={'rare': 'mind_transfer', 'rare_stage': 1}, params={'range': 16.0, 'confuse_t': 100, 'confuse_t_master': 180},
      sounds=S('minecraft:block.amethyst_block.chime', '', 'minecraft:block.amethyst_block.resonate'),
      desc='Scramble a target\'s mind: mobs attack whoever is nearest, players lose their bearings.'),
    J('mind_transfer', 'Mind Transfer', 'rare', 'chunin', 'mind_transfer', 'toggle', 40, 600, ['ram', 'horse'], 'point_forward', per_s=5, novice=12, master=3,
      requires={'rare': 'mind_transfer', 'rare_stage': 2}, params={'range': 20.0, 'max_t': 400, 'max_t_master': 800, 'player_t': 60},
      sounds=S('minecraft:block.amethyst_block.chime', '', 'minecraft:entity.allay.item_given'),
      desc='Send your mind into a mob and fight as it while your body lies still.'),
    J('mind_clone_switch', 'Mind Clone Switch', 'rare', 'jonin', 'mind_clone_switch', 'instant', 50, 600, ['ram', 'horse', 'tiger'], 'point_forward',
      novice=12, master=3, requires={'rare': 'mind_transfer', 'rare_stage': 3}, params={'range': 18.0, 'targets': 3, 'targets_master': 6, 'turn_t': 200},
      sounds=S('minecraft:block.amethyst_block.chime', '', 'minecraft:entity.evoker.prepare_wololo'),
      desc='Take several minds at once and turn them on each other.'),
    # ---------------------------------------------------------------- 0.2 rare abilities
    J('ice_senbon', 'Ice Senbon', 'rare', 'genin', 'volley', 'instant', 15, 80, ['ram'], 'throw_overhand', novice=6, master=1,
      requires={'rare': 'ice_release', 'rare_stage': 1},
      params={'shape': 'ice_needle', 'count': 6, 'count_master': 10, 'speed': 2.4, 'radius': 0.2, 'damage': 2.5, 'damage_master': 4.0, 'blast': 0.5,
              'spread': 10, 'home': 0.05, 'range': 30, 'interval_t': 1, 'chill_t': 40},
      sounds=S('minecraft:block.glass.place', '', 'minecraft:block.glass.break'), version='0.2', desc='A fan of ice needles that chill what they hit.'),
    J('ice_mirrors', 'Demonic Ice Mirrors', 'rare', 'chunin', 'ice_mirrors', 'instant', 50, 500, ['ram', 'snake', 'bird'], 'seal_release', novice=12, master=3,
      requires={'rare': 'ice_release', 'rare_stage': 2},
      params={'range': 18.0, 'mirrors': 6, 'mirrors_master': 8, 'volleys': 8, 'volleys_master': 12, 'damage': 2.5, 'damage_master': 4.0, 'life_t': 200},
      sounds=S('minecraft:block.glass.place', '', 'minecraft:block.glass.break'), version='0.2',
      desc='Mirrors of ice rise around the target. You slip between them and throw needles from every side.'),
    J('ice_dome', 'Hidden Mist Ice Dome', 'rare', 'jonin', 'ice_dome', 'instant', 80, 900, ['tiger', 'ram', 'snake', 'bird'], 'sky_call', novice=16, master=4,
      requires={'rare': 'ice_release', 'rare_stage': 3},
      params={'radius': 7.0, 'radius_master': 10.0, 'damage': 2.0, 'damage_master': 3.0, 'every_t': 20, 'life_t': 200},
      sounds=S('minecraft:block.powder_snow.place', 'minecraft:weather.rain.above', 'minecraft:block.glass.break'), version='0.2',
      desc='A freezing mist and a dome of ice close over the area. Enemies inside freeze over time.'),
    J('byakugan', 'Byakugan', 'rare', 'genin', 'byakugan', 'toggle', 10, 100, ['ram'], 'seal_release', per_s=1.5, novice=4, master=1, signless=2,
      requires={'rare': 'byakugan', 'rare_stage': 1}, params={'range': 48.0, 'range_master': 80.0},
      sounds=S('minecraft:block.beacon.activate', '', ''), version='0.2',
      desc='All-seeing eyes: every living thing within range shows through walls. Gentle Fist strikes close tenketsu.'),
    J('sixty_four_palms', 'Eight Trigrams Sixty-Four Palms', 'rare', 'chunin', 'palms', 'instant', 40, 500, [], 'palm_push', signless=0,
      requires={'rare': 'byakugan', 'rare_stage': 2}, tags=['melee'],
      params={'reach': 3.5, 'damage': 1.0, 'damage_master': 1.6, 'drain': 1.5, 'seal_t': 200}, version='0.2',
      sounds=S('minecraft:entity.player.attack.weak', '', 'minecraft:entity.player.attack.strong'),
      desc='Sixty-four rapid palm strikes that close the target\'s chakra points: their chakra drains and they weaken.'),
    J('rotation', 'Eight Trigrams Palm Rotation', 'rare', 'jonin', 'rotation', 'instant', 35, 240, [], 'spin_kick', signless=0,
      requires={'rare': 'byakugan', 'rare_stage': 3}, params={'radius': 3.5, 'radius_master': 5.0, 'damage': 6.0, 'damage_master': 10.0, 'knock': 2.6, 'spin_t': 24},
      sounds=S('minecraft:entity.breeze.wind_burst', 'minecraft:entity.breeze.idle_air', 'minecraft:entity.player.attack.knockback'), version='0.2',
      desc='Spin while releasing chakra from every point: a dome that throws everything back and stops projectiles.'),
    J('sharingan', 'Sharingan', 'rare', 'genin', 'sharingan', 'toggle', 10, 100, [], 'seal_release', per_s=2, signless=0,
      requires={'rare': 'sharingan', 'rare_stage': 1}, params={'dodge': 0.25, 'dodge_master': 0.45, 'copy_range': 24.0},
      sounds=S('minecraft:block.beacon.activate', '', ''), version='0.2',
      desc='One tomoe: you read attacks and slip some of them. Resists genjutsu. Two tomoe: copy a jutsu you watch being cast.'),
    J('sharingan_copy', 'Sharingan: Copy', 'rare', 'chunin', 'copy', 'instant', 0, 40, [], 'seal_release', signless=0,
      requires={'rare': 'sharingan', 'rare_stage': 2}, params={'cost_mult': 1.25}, version='0.2',
      sounds=S('minecraft:block.amethyst_block.chime', '', ''),
      desc='Cast the last jutsu you copied with the Sharingan, for 25% more chakra.'),
]


# ---------------------------------------------------------------- 0.3: Invasion of the Leaf and Sasuke Retrieval
SAND = S('minecraft:block.sand.break', 'minecraft:block.sand.step', 'minecraft:block.sand.fall')
JUTSU += [
    J('summoning', 'Summoning Jutsu', 'none', 'chunin', 'summon', 'instant', 50, 400, ['boar', 'dog', 'bird', 'monkey', 'ram'], 'ground_slam',
      novice=14, master=4, tags=['summoning'], sounds=PUFF, version='0.3',
      desc='Calls your contract animal. Sneak while casting (Skilled or better) for the giant one you can ride.'),
    J('multi_shadow_clone', 'Multi Shadow Clone', 'none', 'chunin', 'shadow_clone', 'instant', 120, 900, ['cross'], 'seal_release', novice=12, master=3,
      requires={'mastery_tier': {'shadow_clone': 2}},
      params={'count': 8, 'count_master': 16, 'life_t': 600, 'life_t_master': 900, 'damage': 4.0, 'damage_master': 6.0}, sounds=PUFF, version='0.3',
      desc='A crowd of solid clones that swarm your foes.'),
    J('curse_mark', 'Curse Mark', 'none', 'genin', 'curse_mark', 'toggle', 0, 400, [], 'power_flex', signless=0, per_s=1,
      tags=['curse_mark'], params={'damage': 0.25, 'speed': 0.2, 'hp_per_s': 0.5}, sounds=S('minecraft:entity.wither.ambient'), version='0.3',
      desc='Let the mark spread: more damage and speed, paid for in health. It never takes you below two hearts.'),
    # the one-tail's jutsu, known only to its jinchuriki
    J('sand_coffin', 'Sand Coffin', 'bijuu', 'genin', 'sand_coffin', 'instant', 30, 200, [], 'point_forward', signless=0, tags=['bijuu_shukaku'],
      params={'range': 24, 'hold_t': 60, 'hold_t_master': 80, 'damage': 2.0, 'damage_master': 3.0}, sounds=SAND, version='0.3',
      desc='Sand pours over the target and packs tight: held fast and slowly crushed.'),
    J('sand_burial', 'Sand Burial', 'bijuu', 'genin', 'sand_burial', 'instant', 40, 240, [], 'pulse_crouch', signless=0, tags=['bijuu_shukaku'],
      params={'range': 24, 'radius': 3.0, 'radius_master': 4.5, 'damage': 14.0, 'damage_master': 22.0}, sounds=SAND, version='0.3',
      desc='The sand crushes inward. A target held in Sand Coffin takes double.'),
    J('sand_shield', 'Sand Shield', 'bijuu', 'genin', 'sand_shield', 'toggle', 0, 60, [], 'seal_release', signless=0, per_s=0.5, tags=['bijuu_shukaku'],
      sounds=SAND, version='0.3', desc='Sand rises on its own to meet blows: 60% of each hit is stopped, for 2 chakra a block.'),
    J('meditate', 'Meditate', 'bijuu', 'genin', 'meditate', 'instant', 0, 100, ['ram'], 'seal_release', novice=20, master=10, tags=['bijuu_shukaku', 'bijuu_gyuki', 'bijuu_kurama', 'bijuu_matatabi', 'bijuu_isobu', 'bijuu_son_goku', 'bijuu_kokuo', 'bijuu_saiken', 'bijuu_chomei'],
      sounds={'cast': 'minecraft:block.beacon.activate', 'impact': 'minecraft:block.portal.trigger'},
      version='0.3', desc='Enter your Mindscape, where the beast waits. Beat its will to deepen your bond. Meditate again to leave.'),
    J('shukaku_cloak', 'One-Tail Cloak', 'bijuu', 'genin', 'bijuu_cloak', 'toggle', 0, 200, [], 'power_flex', signless=0, per_s=2, tags=['bijuu_shukaku', 'bond_1'],
      sounds=SAND, version='0.3', desc='A coat of sand and a tail: 30% more damage, more armor and speed.'),
    J('drilling_air_bullet', 'Drilling Air Bullet', 'bijuu', 'genin', 'projectile', 'instant', 35, 160, [], 'palm_push', signless=0, tags=['bijuu_shukaku', 'bond_1'],
      params={'shape': 'air_bullet', 'speed': 1.8, 'radius': 1.4, 'radius_master': 1.8, 'damage': 18.0, 'damage_master': 26.0, 'blast': 3.0, 'range': 40, 'knock': 3.0},
      sounds=S('minecraft:entity.breeze.shoot', '', 'minecraft:entity.generic.explode'), version='0.3',
      desc='A huge ball of compressed air that bores through and bursts.'),
    J('tailed_beast', 'Tailed Beast Transformation', 'bijuu', 'genin', 'tailed_beast', 'instant', 100, 2400, ['ram', 'tiger'], 'sky_call', novice=20, master=8,
      tags=['bijuu_shukaku', 'bijuu_gyuki', 'bijuu_kurama', 'bijuu_matatabi', 'bijuu_isobu', 'bijuu_son_goku', 'bijuu_kokuo', 'bijuu_saiken', 'bijuu_chomei', 'bond_2'], params={'life_t': 1200, 'life_t_master': 1800}, sounds=SAND, version='0.3',
      desc='Become your tailed beast for a minute. Ride from its head; jump fires its great attack and it claws what is in front of it.'),
]

RARE_JUTSU += [
    # Explosion Release
    J('exploding_clay_birds', 'Exploding Clay: Birds', 'rare', 'genin', 'volley', 'instant', 25, 120, [], 'throw_overhand', signless=0,
      requires={'rare': 'explosion_release', 'rare_stage': 1},
      params={'shape': 'clay_bird', 'count': 3, 'count_master': 6, 'speed': 0.8, 'radius': 0.5, 'damage': 7.0, 'damage_master': 10.0, 'blast': 2.5,
              'spread': 18, 'home': 0.12, 'range': 40, 'interval_t': 4}, sounds=S('minecraft:entity.parrot.fly', '', 'minecraft:entity.generic.explode'), version='0.3',
      desc='Little clay birds that fly to your foes and burst.'),
    J('clay_spiders', 'Exploding Clay: Spiders', 'rare', 'chunin', 'volley', 'instant', 30, 160, [], 'throw_overhand', signless=0,
      requires={'rare': 'explosion_release', 'rare_stage': 2},
      params={'shape': 'clay_spider', 'count': 6, 'count_master': 10, 'speed': 0.55, 'radius': 0.4, 'damage': 6.0, 'damage_master': 8.0, 'blast': 2.0,
              'spread': 50, 'home': 0.3, 'range': 30, 'interval_t': 2}, sounds=S('minecraft:entity.spider.step', '', 'minecraft:entity.generic.explode'), version='0.3',
      desc='A swarm of clay spiders that skitter to their targets and detonate.'),
    J('c3', 'C3', 'rare', 'jonin', 'c3', 'instant', 70, 900, ['ram'], 'throw_overhand', novice=10, master=2,
      requires={'rare': 'explosion_release', 'rare_stage': 3},
      params={'range': 30, 'radius': 7.0, 'radius_master': 9.0, 'damage': 30.0, 'damage_master': 42.0, 'fuse_t': 40}, sounds=S('', '', 'minecraft:entity.generic.explode'),
      version='0.3', desc='A giant clay figure that lands and levels everything around it. Art is an explosion.'),
    # Magnet Release
    J('iron_sand_drizzle', 'Iron Sand: Drizzle', 'rare', 'genin', 'volley', 'instant', 25, 140, [], 'point_forward', signless=0,
      requires={'rare': 'magnet_release', 'rare_stage': 1},
      params={'shape': 'iron_sand', 'count': 10, 'count_master': 18, 'speed': 1.6, 'radius': 0.25, 'damage': 2.5, 'damage_master': 3.5, 'blast': 0.0,
              'spread': 14, 'range': 30, 'interval_t': 1, 'poison_t': 40}, sounds=S('minecraft:block.chain.place', '', 'minecraft:block.chain.hit'), version='0.3',
      desc='A rain of iron sand needles.'),
    J('iron_sand_spikes', 'Iron Sand: Spikes', 'rare', 'chunin', 'iron_spikes', 'instant', 35, 200, [], 'ground_slam', signless=0,
      requires={'rare': 'magnet_release', 'rare_stage': 2},
      params={'length': 12, 'length_master': 16, 'width': 2.5, 'damage': 12.0, 'damage_master': 18.0, 'root_t': 30}, sounds=S('minecraft:block.anvil.place'),
      version='0.3', desc='Black iron spikes burst from the ground in a line, pinning what they pierce.'),
    J('iron_sand_world_order', 'Iron Sand: World Order', 'rare', 'jonin', 'world_order', 'instant', 70, 700, ['ram', 'snake'], 'sky_call', novice=12, master=3,
      requires={'rare': 'magnet_release', 'rare_stage': 3},
      params={'range': 30, 'radius': 6.0, 'radius_master': 8.0, 'damage': 26.0, 'damage_master': 36.0, 'gather_t': 30},
      sounds=S('minecraft:block.chain.place', '', 'minecraft:block.anvil.land'), version='0.3',
      desc='A sphere of iron sand gathers over the target, then spears out in every direction.'),
    # Dead Bone Pulse
    J('finger_bullets', 'Finger Bone Bullets', 'rare', 'genin', 'volley', 'instant', 20, 100, [], 'point_forward', signless=0,
      requires={'rare': 'dead_bone_pulse', 'rare_stage': 1},
      params={'shape': 'bone_bullet', 'count': 5, 'count_master': 10, 'speed': 2.4, 'radius': 0.2, 'damage': 4.0, 'damage_master': 5.5, 'blast': 0.0,
              'spread': 4, 'range': 30, 'interval_t': 2}, sounds=S('minecraft:entity.skeleton.shoot', '', 'minecraft:entity.skeleton.hurt'), version='0.3',
      desc='Bones fired from your fingertips like bullets.'),
    J('larch_dance', 'Dance of the Larch', 'rare', 'chunin', 'larch_dance', 'instant', 30, 200, [], 'spin_kick', signless=0,
      requires={'rare': 'dead_bone_pulse', 'rare_stage': 2},
      params={'radius': 3.5, 'radius_master': 4.5, 'damage': 12.0, 'damage_master': 18.0, 'root_t': 20}, sounds=S('minecraft:entity.skeleton.hurt'), version='0.3',
      desc='Bone spikes burst out of your whole body and impale everything close.'),
    J('bracken_dance', 'Dance of the Bracken', 'rare', 'jonin', 'bracken_dance', 'instant', 70, 800, ['ram'], 'ground_slam', novice=10, master=2,
      requires={'rare': 'dead_bone_pulse', 'rare_stage': 3},
      params={'length': 20, 'length_master': 28, 'width': 4.0, 'damage': 22.0, 'damage_master': 32.0, 'root_t': 50, 'restore_t': 400},
      sounds=S('minecraft:block.bone_block.place', '', 'minecraft:block.bone_block.break'), version='0.3',
      desc='A forest of great bones erupts from the ground ahead.'),
]

RARES = {
    'shadow_possession': ({'tier': 'common', 'weight': 25, 'version': '0.1', 'palette': {'mid': '#1a1a24', 'light': '#4b4b63', 'dark': '#050508', 'accent': '#8a8aa8'},
                           'stages': [{'rank': 'genin', 'jutsu': ['shadow_bind']}, {'rank': 'chunin', 'jutsu': ['shadow_neck_bind']},
                                      {'rank': 'jonin', 'jutsu': ['shadow_stitching']}]}, 'Shadow Possession'),
    'mind_transfer': ({'tier': 'common', 'weight': 25, 'version': '0.1', 'palette': {'mid': '#c49af0', 'light': '#f2e2ff', 'dark': '#4b2a6e', 'accent': '#ffd6f5'},
                       'stages': [{'rank': 'genin', 'jutsu': ['mind_disturbance']}, {'rank': 'chunin', 'jutsu': ['mind_transfer']},
                                  {'rank': 'jonin', 'jutsu': ['mind_clone_switch']}]}, 'Mind Transfer'),
    'ice_release': ({'tier': 'uncommon', 'weight': 30, 'version': '0.2', 'palette': {'mid': '#8fd3f4', 'light': '#e8f8ff', 'dark': '#2c6a8a', 'accent': '#ffffff'},
                     'stages': [{'rank': 'genin', 'jutsu': ['ice_senbon']}, {'rank': 'chunin', 'jutsu': ['ice_mirrors']},
                                {'rank': 'jonin', 'jutsu': ['ice_dome']}]}, 'Ice Release'),
    'byakugan': ({'tier': 'rare', 'weight': 15, 'version': '0.2', 'palette': {'mid': '#c9c2e8', 'light': '#f6f3ff', 'dark': '#5a4f8a', 'accent': '#a7d8ff'},
                  'stages': [{'rank': 'genin', 'jutsu': ['byakugan']}, {'rank': 'chunin', 'jutsu': ['sixty_four_palms']},
                             {'rank': 'jonin', 'jutsu': ['rotation']}]}, 'Byakugan'),
    'sharingan': ({'tier': 'legendary', 'weight': 5, 'version': '0.2', 'palette': {'mid': '#c0141e', 'light': '#ff6a5a', 'dark': '#2a0406', 'accent': '#101010'},
                   'stages': [{'rank': 'genin', 'jutsu': ['sharingan']}, {'rank': 'chunin', 'jutsu': ['sharingan_copy']}]}, 'Sharingan'),
    'explosion_release': ({'tier': 'rare', 'weight': 12, 'version': '0.3', 'palette': {'mid': '#e8dcc0', 'light': '#fff6e0', 'dark': '#8a7a5a', 'accent': '#ffb040'},
                           'stages': [{'rank': 'genin', 'jutsu': ['exploding_clay_birds']}, {'rank': 'chunin', 'jutsu': ['clay_spiders']},
                                      {'rank': 'jonin', 'jutsu': ['c3']}]}, 'Explosion Release'),
    'magnet_release': ({'tier': 'rare', 'weight': 12, 'version': '0.3', 'palette': {'mid': '#3a3a44', 'light': '#8a8a9a', 'dark': '#101014', 'accent': '#c0a060'},
                        'stages': [{'rank': 'genin', 'jutsu': ['iron_sand_drizzle']}, {'rank': 'chunin', 'jutsu': ['iron_sand_spikes']},
                                   {'rank': 'jonin', 'jutsu': ['iron_sand_world_order']}]}, 'Magnet Release'),
    'dead_bone_pulse': ({'tier': 'legendary', 'weight': 5, 'version': '0.3', 'palette': {'mid': '#e8e4d8', 'light': '#ffffff', 'dark': '#8a8478', 'accent': '#6a3a8a'},
                         'stages': [{'rank': 'genin', 'jutsu': ['finger_bullets']}, {'rank': 'chunin', 'jutsu': ['larch_dance']},
                                    {'rank': 'jonin', 'jutsu': ['bracken_dance']}]}, 'Dead Bone Pulse'),
}


# ---------------------------------------------------------------- 0.4: Time skip and Shippuden start
JUTSU += [
    J('gates_4_6', 'Eight Gates: Gates 4 to 6', 'taijutsu', 'jonin', 'gates', 'toggle', 0, 600, [], 'power_flex', signless=0, tags=['strong_fist'],
      requires={'mastery_tier': {'eight_gates': 2}}, params={'speed': 0.45, 'damage': 0.6, 'hp_per_s': 1.5, 'high': 1},
      sounds=S('minecraft:entity.warden.heartbeat', 'minecraft:block.fire.ambient', ''), version='0.4',
      desc='Force open the fourth to sixth gates: 45% more speed, 60% more damage, green steam pouring off you, 1.5 HP a second. Unlocks Morning Peacock.'),
    J('morning_peacock', 'Morning Peacock', 'taijutsu', 'jonin', 'peacock', 'instant', 0, 500, [], 'palm_push', signless=0, tags=['melee', 'strong_fist'],
      params={'reach': 7.0, 'cone': 40, 'hits': 12, 'damage': 4.0, 'damage_master': 6.5, 'burn_t': 60, 'self_hp': 3.0},
      sounds=S('minecraft:entity.player.attack.strong', 'minecraft:entity.blaze.shoot', 'minecraft:entity.generic.explode'), version='0.4',
      desc='With the sixth gate open: punches so fast they catch fire, a fan of burning fists that hammers everything in front of you.'),
    J('chidori_stream', 'Chidori Stream', 'lightning', 'jonin', 'chidori_stream', 'instant', 45, 260, ['ox', 'hare'], 'pulse_crouch', novice=8, master=2,
      requires={'mastery_tier': {'chidori': 3}}, params={'radius': 4.5, 'radius_master': 6.5, 'damage': 14.0, 'damage_master': 22.0, 'stun_t': 40},
      sounds=S('minecraft:entity.lightning_bolt.thunder', 'minecraft:block.beacon.ambient', 'minecraft:entity.lightning_bolt.impact'), version='0.4',
      desc='Lightning pours out of your whole body: everything close is shocked and stunned. Learned from the scroll the Valley of the End leaves you.'),
    J('curse_mark_2', 'Curse Mark: Stage 2', 'none', 'jonin', 'curse_mark', 'toggle', 0, 800, [], 'power_flex', signless=0, per_s=2,
      tags=['curse_mark', 'curse_2'], params={'damage': 0.6, 'speed': 0.35, 'hp_per_s': 1.5, 'stage': 2, 'weak_t': 200},
      sounds=S('minecraft:entity.wither.spawn'), version='0.4',
      desc='The mark swallows you: grey skin, hand-shaped wings, 60% more damage and a stronger Chidori. Heavy health drain, and you are weak after.'),
]

RARE_JUTSU += [
    # Wood Release
    J('four_pillar_house', 'Four Pillar House', 'rare', 'genin', 'pillar_house', 'instant', 40, 1200, ['tiger', 'snake'], 'ground_slam', novice=10, master=3,
      requires={'rare': 'wood_release', 'rare_stage': 1}, params={'life_t': 2400, 'regen': 1},
      sounds=S('minecraft:block.wood.place', 'minecraft:block.bamboo_wood.place', 'minecraft:block.wood.break'), version='0.4',
      desc='A wooden house grows up out of the ground around you. Allies inside heal. It sinks away after two minutes.'),
    J('deep_forest', 'Deep Forest Emergence', 'rare', 'chunin', 'deep_forest', 'instant', 50, 400, ['snake', 'tiger'], 'ground_slam', novice=10, master=3,
      requires={'rare': 'wood_release', 'rare_stage': 2},
      params={'range': 24, 'radius': 7.0, 'radius_master': 10.0, 'damage': 10.0, 'damage_master': 16.0, 'root_t': 60, 'restore_t': 400},
      sounds=S('minecraft:block.wood.place', '', 'minecraft:block.wood.break'), version='0.4',
      desc='Trees burst out of the ground in a wide field: they spear, then bind everyone caught in their branches.'),
    J('wood_dragon', 'Wood Dragon', 'rare', 'jonin', 'wood_dragon', 'instant', 80, 900, ['dragon', 'snake', 'tiger'], 'dragon_release', novice=14, master=4,
      requires={'rare': 'wood_release', 'rare_stage': 3},
      params={'range': 30, 'speed': 0.9, 'damage': 24.0, 'damage_master': 34.0, 'hold_t': 80, 'drain': 3.0, 'life_t': 120},
      sounds=S('minecraft:block.wood.place', 'minecraft:block.bamboo_wood.step', 'minecraft:block.wood.break'), version='0.4',
      desc='A dragon of living wood coils out and wraps the target, crushing it and drinking its chakra. It even holds a tailed beast.'),
    # Lava Release
    J('quicklime', 'Quicklime Congealing', 'rare', 'genin', 'volley', 'instant', 25, 140, [], 'fire_breath', signless=0,
      requires={'rare': 'lava_release', 'rare_stage': 1},
      params={'shape': 'quicklime', 'count': 4, 'count_master': 7, 'speed': 1.0, 'radius': 0.6, 'damage': 4.0, 'damage_master': 6.0, 'blast': 1.5,
              'spread': 16, 'range': 24, 'interval_t': 3, 'slow_t': 60, 'slow': 3, 'root_t': 30}, sounds=S('minecraft:entity.slime.squish', '', 'minecraft:block.stone.place'),
      version='0.4', desc='Globs of quicklime that set hard as stone on whatever they hit, pinning it in place.'),
    J('lava_spit', 'Lava Monster', 'rare', 'chunin', 'volley', 'instant', 35, 220, ['ox', 'dragon'], 'fire_breath', novice=8, master=2,
      requires={'rare': 'lava_release', 'rare_stage': 2},
      params={'shape': 'lava_glob', 'count': 5, 'count_master': 8, 'speed': 0.9, 'radius': 0.7, 'damage': 9.0, 'damage_master': 13.0, 'blast': 2.0,
              'spread': 22, 'range': 28, 'interval_t': 3, 'burn_t': 100, 'magma': 1}, sounds=S('minecraft:item.bucket.empty_lava', '', 'minecraft:block.lava.extinguish'),
      version='0.4', desc='Spew molten rock that splashes, burns and leaves pools of magma behind.'),
    J('melting_apparition', 'Melting Apparition', 'rare', 'jonin', 'melting', 'instant', 70, 800, ['tiger', 'dragon', 'ox'], 'ground_slam', novice=12, master=3,
      requires={'rare': 'lava_release', 'rare_stage': 3},
      params={'length': 16, 'length_master': 22, 'width': 5.0, 'damage': 20.0, 'damage_master': 30.0, 'armor_t': 200, 'restore_t': 300},
      sounds=S('minecraft:item.bucket.empty_lava', 'minecraft:block.lava.ambient', 'minecraft:block.lava.extinguish'), version='0.4',
      desc='A rolling wave of corrosive lava pours forward, eating through armor and stone alike.'),
    # Boil Release
    J('acid_mist', 'Skilled Mist', 'rare', 'genin', 'acid_mist', 'instant', 35, 300, ['ram', 'tiger'], 'fire_breath', novice=8, master=2,
      requires={'rare': 'boil_release', 'rare_stage': 1},
      params={'range': 16, 'radius': 4.0, 'radius_master': 6.0, 'damage': 1.5, 'damage_master': 2.5, 'armor': 0.4, 'every_t': 10, 'life_t': 160},
      sounds=S('minecraft:block.fire.extinguish', 'minecraft:block.bubble_column.upwards_ambient', ''), version='0.4',
      desc='A cloud of scalding acid mist that eats armor and burns whoever breathes it.'),
    J('unrivaled_strength', 'Unrivaled Strength', 'rare', 'chunin', 'unrivaled', 'toggle', 20, 400, ['boar'], 'power_flex', per_s=3, novice=6, master=1,
      requires={'rare': 'boil_release', 'rare_stage': 2}, params={'damage': 0.5, 'knock': 1.6, 'armor': 6.0},
      sounds=S('minecraft:block.fire.extinguish', 'minecraft:block.bubble_column.whirlpool_inside', 'minecraft:entity.player.attack.knockback'), version='0.4',
      desc='Steam boils up through your body: your punches hit 50% harder and throw foes back, and the heat hardens your skin.'),
]

RARES.update({
    'wood_release': ({'tier': 'legendary', 'weight': 4, 'version': '0.4', 'palette': {'mid': '#8a6a3a', 'light': '#c8a066', 'dark': '#3e2a14', 'accent': '#5a9a3a'},
                      'stages': [{'rank': 'genin', 'jutsu': ['four_pillar_house']}, {'rank': 'chunin', 'jutsu': ['deep_forest']},
                                 {'rank': 'jonin', 'jutsu': ['wood_dragon']}, {'rank': 'kage', 'jutsu': ['wood_golem', 'thousand_arms']}]}, 'Wood Release'),
    'lava_release': ({'tier': 'uncommon', 'weight': 22, 'version': '0.4', 'palette': {'mid': '#e0501a', 'light': '#ffb040', 'dark': '#4a1a0a', 'accent': '#f0e0c0'},
                      'stages': [{'rank': 'genin', 'jutsu': ['quicklime']}, {'rank': 'chunin', 'jutsu': ['lava_spit']},
                                 {'rank': 'jonin', 'jutsu': ['melting_apparition']}]}, 'Lava Release'),
    'boil_release': ({'tier': 'uncommon', 'weight': 22, 'version': '0.4', 'palette': {'mid': '#d8e8d0', 'light': '#ffffff', 'dark': '#7a9a6a', 'accent': '#c8f040'},
                      'stages': [{'rank': 'genin', 'jutsu': ['acid_mist']}, {'rank': 'chunin', 'jutsu': ['unrivaled_strength']}]}, 'Boil Release'),
})


# ---------------------------------------------------------------- 0.5: Rescue the Kazekage and Akatsuki Hunt (beasts)
BEAST = S('minecraft:entity.ravager.roar', 'minecraft:block.beacon.ambient', 'minecraft:entity.generic.explode')
JUTSU += [
    J('kurama_cloak', 'Nine-Tails Chakra Cloak', 'bijuu', 'genin', 'bijuu_cloak', 'toggle', 0, 200, [], 'power_flex', signless=0, per_s=2,
      tags=['bijuu_kurama', 'bond_1'], sounds=BEAST, version='0.5', desc='A boiling red-orange shroud with fox ears and tails: 30% more damage, armor and speed, and you heal while it burns.'),
    J('gyuki_cloak', 'Eight-Tails Chakra Cloak', 'bijuu', 'genin', 'bijuu_cloak', 'toggle', 0, 200, [], 'power_flex', signless=0, per_s=2,
      tags=['bijuu_gyuki', 'bond_1'], sounds=BEAST, version='0.5', desc='A dark violet shroud with horns and tentacle tails: 30% more damage, armor and speed.'),
    J('tailed_beast_bomb', 'Tailed Beast Bomb', 'bijuu', 'genin', 'beast_bomb', 'charge', 60, 600, [], 'orb_thrust', signless=0, charge=30,
      tags=['bijuu_kurama', 'bijuu_gyuki', 'bijuu_matatabi', 'bijuu_isobu', 'bijuu_son_goku', 'bijuu_kokuo', 'bijuu_saiken', 'bijuu_chomei', 'bond_1'],
      params={'range': 60, 'speed': 1.4, 'radius': 1.2, 'radius_master': 1.6, 'damage': 30.0, 'damage_master': 44.0, 'blast': 6.0, 'blast_master': 8.0},
      sounds=BEAST, version='0.5', desc='Pull black and white chakra into a dense sphere, swallow it and fire it out. A huge blast where it lands.'),
    J('fox_fire', 'Fox Fire', 'bijuu', 'genin', 'volley', 'instant', 25, 120, [], 'palm_push', signless=0, tags=['bijuu_kurama'],
      params={'shape': 'fox_fire', 'count': 5, 'count_master': 9, 'speed': 1.2, 'radius': 0.6, 'damage': 7.0, 'damage_master': 10.0, 'blast': 1.8,
              'spread': 24, 'home': 0.15, 'range': 36, 'interval_t': 2, 'burn_t': 80}, sounds=FIRE, version='0.5',
      desc='Balls of the fox\'s red chakra that seek out foes and burst into flame.'),
    J('tentacle_grab', 'Tentacle Grab', 'bijuu', 'genin', 'tentacle_grab', 'instant', 25, 160, [], 'point_forward', signless=0, tags=['bijuu_gyuki'],
      params={'range': 16, 'damage': 8.0, 'damage_master': 12.0, 'hold_t': 40}, sounds=S('minecraft:entity.squid.squirt', '', 'minecraft:entity.player.attack.strong'),
      version='0.5', desc='A great tentacle lashes out, wraps a foe and drags it to you.'),
    J('lariat', 'Lariat', 'bijuu', 'genin', 'lariat', 'instant', 35, 240, [], 'chidori_lunge', signless=0, tags=['bijuu_gyuki', 'bond_1', 'melee'],
      params={'length': 14, 'damage': 18.0, 'damage_master': 26.0, 'knock': 2.8}, sounds=BOLT, version='0.5',
      desc='Charge forward wrapped in lightning, arm out, and clothesline everything in your path.'),
]


# ---------------------------------------------------------------- 0.6: the six remaining tailed beasts
def CLOAK(id, beast, name, desc):
    return J(id, name, 'bijuu', 'genin', 'bijuu_cloak', 'toggle', 0, 200, [], 'power_flex', signless=0, per_s=2,
             tags=['bijuu_' + beast, 'bond_1'], sounds=BEAST, version='0.6', desc=desc)

JUTSU += [
    CLOAK('matatabi_cloak', 'matatabi', 'Two-Tails Chakra Cloak', 'A shroud of blue flame with cat ears and two tails: 30% more damage, armor and speed.'),
    CLOAK('isobu_cloak', 'isobu', 'Three-Tails Chakra Cloak', 'A sea-green shroud with a coral-spiked back and three tails: 30% more damage, armor and speed.'),
    CLOAK('son_goku_cloak', 'son_goku', 'Four-Tails Chakra Cloak', 'A red shroud veined with magma and four tails: 30% more damage, armor and speed.'),
    CLOAK('kokuo_cloak', 'kokuo', 'Five-Tails Chakra Cloak', 'A white shroud trailing steam, with horns and five tails: 30% more damage, armor and speed.'),
    CLOAK('saiken_cloak', 'saiken', 'Six-Tails Chakra Cloak', 'A pale, slick shroud with six short tails: 30% more damage, armor and speed.'),
    CLOAK('chomei_cloak', 'chomei', 'Seven-Tails Chakra Cloak', 'A green shroud with glassy wings: 30% more damage, armor and speed, and you fall slowly.'),
    J('will_o_wisp', 'Will-o\'-Wisp', 'bijuu', 'genin', 'volley', 'instant', 25, 120, [], 'palm_push', signless=0, tags=['bijuu_matatabi'],
      params={'shape': 'blue_fire', 'count': 4, 'count_master': 7, 'speed': 1.0, 'radius': 0.7, 'damage': 7.0, 'damage_master': 10.0, 'blast': 2.0,
              'spread': 30, 'home': 0.18, 'range': 36, 'interval_t': 3, 'burn_t': 120}, sounds=FIRE, version='0.6',
      desc='Floating blocks of blue flame drift out, hunt down foes and burst. The fire clings longer than normal fire.'),
    J('cat_claws', 'Blue Fire Claws', 'bijuu', 'genin', 'claw_swipe', 'instant', 20, 80, [], 'slash_wide', signless=0, tags=['bijuu_matatabi', 'melee'],
      params={'reach': 5.0, 'reach_master': 6.5, 'angle': 80, 'damage': 11.0, 'damage_master': 15.0, 'burn_t': 80, 'knock': 0.8, 'fx': 'cat_claws'},
      sounds=FIRE, version='0.6', desc='A wide raking swipe of blue-fire claws that sets everything in front of you alight.'),
    J('coral_spikes', 'Coral Spikes', 'bijuu', 'genin', 'coral_spikes', 'instant', 25, 140, [], 'ground_slam', signless=0, tags=['bijuu_isobu'],
      params={'length': 14, 'length_master': 20, 'damage': 10.0, 'damage_master': 14.0, 'root_t': 40, 'restore_t': 140}, sounds=EARTH, version='0.6',
      desc='A line of jagged coral bursts out of the ground ahead, spearing foes and pinning them where they stand.'),
    J('shell_spin', 'Shell Spin', 'bijuu', 'genin', 'beast_ram', 'instant', 30, 200, [], 'chidori_lunge', signless=0, tags=['bijuu_isobu', 'melee'],
      params={'length': 12, 'length_master': 16, 'damage': 14.0, 'damage_master': 20.0, 'knock': 2.6, 'trail': 'shell', 'fx': 'shell_spin'},
      sounds=S('minecraft:entity.turtle.shamble', '', 'minecraft:entity.player.attack.knockback'), version='0.6',
      desc='Pull in tight behind a spinning shell of chakra and roll straight through everything ahead.'),
    J('magma_fist', 'Magma Fist', 'bijuu', 'genin', 'beast_ram', 'instant', 30, 200, [], 'chidori_lunge', signless=0, tags=['bijuu_son_goku', 'melee'],
      params={'length': 10, 'length_master': 14, 'damage': 16.0, 'damage_master': 22.0, 'knock': 2.8, 'trail': 'magma', 'fx': 'magma_fist'},
      sounds=FIRE, version='0.6', desc='Charge behind a fist of molten stone. Foes are set on fire and the path is left a trail of magma.'),
    J('steam_ram', 'Steam Ram', 'bijuu', 'genin', 'beast_ram', 'instant', 30, 200, [], 'chidori_lunge', signless=0, tags=['bijuu_kokuo', 'melee'],
      params={'length': 16, 'length_master': 22, 'damage': 14.0, 'damage_master': 20.0, 'knock': 3.2, 'trail': 'steam', 'fx': 'steam_ram'},
      sounds=S('minecraft:block.fire.extinguish', '', 'minecraft:entity.player.attack.knockback'), version='0.6',
      desc='Wrapped in scalding steam, gallop straight ahead and toss everything in your path.'),
    J('acid_bubbles', 'Corrosive Bubbles', 'bijuu', 'genin', 'volley', 'instant', 25, 140, [], 'palm_push', signless=0, tags=['bijuu_saiken'],
      params={'shape': 'acid_bubble', 'count': 6, 'count_master': 10, 'speed': 0.7, 'radius': 0.8, 'damage': 5.0, 'damage_master': 8.0, 'blast': 2.4,
              'spread': 34, 'home': 0.08, 'range': 28, 'interval_t': 2, 'slow_t': 80, 'slow': 1}, sounds=S('minecraft:entity.slime.squish', '', 'minecraft:entity.slime.squish_small'),
      version='0.6', desc='Spit a stream of sticky acid bubbles that pop on contact, burning and slowing what they touch.'),
    J('scale_powder', 'Scale Powder', 'bijuu', 'genin', 'claw_swipe', 'instant', 20, 160, [], 'palm_push', signless=0, tags=['bijuu_chomei'],
      params={'reach': 10.0, 'reach_master': 13.0, 'angle': 60, 'damage': 4.0, 'damage_master': 6.0, 'blind_t': 100, 'fx': 'scale_powder'},
      sounds=S('minecraft:entity.bee.loop_aggressive', '', ''), version='0.6',
      desc='Beat your wings and throw a glittering cloud of scale powder ahead. Foes caught in it are blinded and weakened.'),
    J('wing_gust', 'Wing Gust', 'bijuu', 'genin', 'claw_swipe', 'instant', 20, 120, [], 'palm_push', signless=0, tags=['bijuu_chomei'],
      params={'reach': 14.0, 'reach_master': 18.0, 'angle': 50, 'damage': 8.0, 'damage_master': 12.0, 'knock': 3.0, 'fx': 'wing_gust'},
      sounds=WIND, version='0.6', desc='One huge downbeat of the wings: a wall of wind that hurls foes away.'),
]


# ---------------------------------------------------------------- 0.5: Mangekyo, Sage Mode, Storm and Scorch Release
MS = S('minecraft:block.beacon.deactivate', 'minecraft:block.respawn_anchor.charge', 'minecraft:entity.wither.shoot')
JUTSU += [
    J('amaterasu', 'Amaterasu', 'mangekyo', 'genin', 'amaterasu', 'instant', 40, 400, [], 'point_forward', signless=0, tags=['mangekyo_amaterasu'],
      params={'range': 32, 'damage': 2.0, 'damage_master': 3.5, 'burn_t': 200, 'burn_t_master': 300, 'eyesight': 6}, sounds=MS, version='0.5',
      desc='Black flames burst into being wherever you look. They cling and burn, and water won\'t put them out. Wears on your eyesight.'),
    J('tsukuyomi', 'Tsukuyomi', 'mangekyo', 'genin', 'tsukuyomi', 'instant', 40, 600, [], 'seal_release', signless=0, tags=['mangekyo_tsukuyomi'],
      params={'range': 16, 'hold_t': 80, 'hold_t_master': 140, 'damage': 10.0, 'damage_master': 18.0, 'eyesight': 8}, sounds=MS, version='0.5',
      desc='Meet their eyes and trap their mind in your world for what feels like days. Frozen, blinded and hurt. Wears on your eyesight.'),
    J('susanoo', 'Susanoo', 'mangekyo', 'genin', 'susanoo', 'toggle', 30, 600, [], 'power_flex', signless=0, per_s=4, tags=['mangekyo_susanoo'],
      params={'eyesight_per_s': 0.25}, sounds=S('minecraft:block.respawn_anchor.charge', 'minecraft:block.beacon.ambient', 'minecraft:entity.player.attack.sweep'),
      version='0.5', desc='A spectral warrior of chakra forms around you. It grows with mastery: ribcage, then a skeleton with an arm, then a full warrior with a sword.'),
    J('kagutsuchi', 'Blaze Release: Kagutsuchi', 'mangekyo', 'genin', 'kagutsuchi', 'instant', 45, 500, [], 'ground_slam', signless=0, tags=['mangekyo_kagutsuchi'],
      params={'length': 14, 'length_master': 20, 'width': 2.5, 'damage': 14.0, 'damage_master': 22.0, 'burn_t': 160, 'eyesight': 6}, sounds=MS, version='0.5',
      desc='Shape the black flames into a line of spikes that tears up the ground ahead.'),
    # Sage Mode (toads)
    J('gather_nature', 'Gather Natural Energy', 'sage', 'jonin', 'gather_nature', 'channel', 0, 40, [], 'seal_release', signless=0, tags=['sage_any'],
      sounds=S('minecraft:block.amethyst_block.resonate', 'minecraft:block.amethyst_block.chime', ''), version='0.5',
      desc='Stand perfectly still and draw nature\'s energy into you. Stop before the bar overfills, or you turn to stone.'),
    J('sage_mode', 'Sage Mode', 'sage', 'jonin', 'sage_mode', 'toggle', 0, 200, [], 'power_flex', signless=0, tags=['sage_toad'],
      params={'damage': 0.3, 'reach': 1.5, 'drain_per_s': 1.5}, sounds=S('minecraft:block.amethyst_block.resonate', '', ''), version='0.5',
      desc='Spend natural energy: 30% more damage, Frog Kumite (your blows reach farther) and sensing. Ends when the energy runs out.'),
    J('sage_rasengan', 'Sage Art: Massive Rasengan', 'sage', 'jonin', 'rasengan', 'charge', 40, 300, [], 'orb_thrust', hold='orb_hold', signless=0, charge=30,
      tags=['sage_toad', 'melee', 'in_sage_mode'],
      params={'damage': 34.0, 'damage_master': 50.0, 'radius': 1.4, 'radius_master': 2.0, 'lunge': 1.3, 'knock': 3.6, 'knock_master': 4.6, 'grind_t': 12},
      sounds=S('minecraft:block.beacon.activate', 'minecraft:block.beacon.ambient', 'minecraft:entity.generic.explode'), version='0.5',
      desc='In Sage Mode only: a Rasengan the size of a boulder, driven home with nature\'s strength.'),
]

RARE_JUTSU += [
    # Storm Release
    J('laser_circus', 'Laser Circus', 'rare', 'genin', 'volley', 'instant', 35, 200, ['tiger', 'dragon'], 'point_forward', novice=8, master=2,
      requires={'rare': 'storm_release', 'rare_stage': 1},
      params={'shape': 'laser', 'count': 6, 'count_master': 10, 'speed': 2.4, 'radius': 0.25, 'damage': 6.0, 'damage_master': 9.0, 'blast': 0.0,
              'spread': 40, 'home': 0.35, 'range': 40, 'interval_t': 1}, sounds=BOLT, version='0.5',
      desc='Beams of storm light that bend in the air and hunt down every foe in front of you.'),
    J('storm_dragon', 'Storm Release: Thunder Dragon', 'rare', 'jonin', 'projectile', 'instant', 70, 700, ['dragon', 'tiger', 'ox'], 'dragon_release', novice=14, master=4,
      requires={'rare': 'storm_release', 'rare_stage': 2},
      params={'shape': 'storm_dragon', 'speed': 1.1, 'radius': 1.4, 'radius_master': 2.0, 'damage': 30.0, 'damage_master': 44.0, 'blast': 4.5, 'range': 50, 'knock': 2.0},
      sounds=BOLT, version='0.5', desc='A dragon of storm-cloud and lightning roars out and bursts over its target.'),
    # Scorch Release
    J('scorch_orbs', 'Scorch Release: Orbs', 'rare', 'genin', 'scorch_orbs', 'instant', 30, 300, ['ram', 'ox'], 'sky_call', novice=8, master=2,
      requires={'rare': 'scorch_release', 'rare_stage': 1},
      params={'count': 3, 'count_master': 5, 'radius': 6.0, 'damage': 4.0, 'damage_master': 6.0, 'every_t': 15, 'life_t': 200, 'dry_t': 80}, sounds=FIRE, version='0.5',
      desc='Spinning orbs of scorching heat circle you and sear whoever comes close, drying them out.'),
    J('steaming_murder', 'Extreme Steaming Murder', 'rare', 'chunin', 'scorch_strike', 'instant', 50, 500, ['ram', 'ox', 'tiger'], 'orb_thrust', novice=10, master=3,
      requires={'rare': 'scorch_release', 'rare_stage': 2},
      params={'range': 24, 'damage': 26.0, 'damage_master': 38.0, 'dry_t': 200}, sounds=FIRE, version='0.5',
      desc='The orbs fly into a single foe and boil the water out of them: heavy damage and they wither.'),
]

RARES.update({
    'storm_release': ({'tier': 'rare', 'weight': 10, 'version': '0.5', 'palette': {'mid': '#5aa8ff', 'light': '#e0f0ff', 'dark': '#1a2a5a', 'accent': '#40e0d0'},
                       'stages': [{'rank': 'genin', 'jutsu': ['laser_circus']}, {'rank': 'jonin', 'jutsu': ['storm_dragon']}]}, 'Storm Release'),
    'scorch_release': ({'tier': 'uncommon', 'weight': 20, 'version': '0.5', 'palette': {'mid': '#ff7a2a', 'light': '#ffe0a0', 'dark': '#7a2a0a', 'accent': '#ffffff'},
                        'stages': [{'rank': 'genin', 'jutsu': ['scorch_orbs']}, {'rank': 'chunin', 'jutsu': ['steaming_murder']}]}, 'Scorch Release'),
})


# ---------------------------------------------------------------- 0.6: Pain's Assault and Five Kage Summit
KAGE_S = S('minecraft:block.respawn_anchor.set_spawn', 'minecraft:block.beacon.ambient', 'minecraft:entity.generic.explode')
JUTSU += [
    J('gate_7', 'Eight Gates: Gate of Wonder', 'taijutsu', 'jonin', 'gates', 'toggle', 0, 900, [], 'power_flex', signless=0, tags=['strong_fist'],
      requires={'mastery_tier': {'gates_4_6': 2}}, params={'speed': 0.6, 'damage': 0.8, 'hp_per_s': 3.0, 'high': 2, 'weak_after_t': 400},
      sounds=S('minecraft:entity.warden.heartbeat', 'minecraft:block.fire.ambient', ''), version='0.6',
      desc='Force the seventh gate: 60% more speed, 80% more damage, blue steam pouring off you, 3 HP a second, and weakness when it closes. Unlocks Daytime Tiger.'),
    J('daytime_tiger', 'Daytime Tiger', 'taijutsu', 'jonin', 'daytime_tiger', 'instant', 0, 800, [], 'palm_push', signless=0, tags=['strong_fist'],
      params={'radius': 2.0, 'radius_master': 2.6, 'speed': 1.6, 'range': 48, 'damage': 32.0, 'damage_master': 46.0, 'blast': 5.0, 'blast_master': 7.0,
              'knock': 3.5, 'self_hp': 4.0}, sounds=S('minecraft:entity.player.attack.strong', 'minecraft:entity.breeze.wind_burst', 'minecraft:entity.generic.explode'),
      version='0.6', desc='With the seventh gate open: one punch compresses the air into a tiger\'s head that tears down the line and bursts.'),
    J('flying_thunder_god', 'Flying Thunder God', 'none', 'kage', 'flying_thunder_god', 'instant', 30, 40, ['tiger'], 'seal_release', novice=6, master=1, tags=['fuinjutsu'],
      params={'range': 120, 'range_master': 300, 'mark_range': 24, 'damage': 8.0, 'damage_master': 14.0},
      sounds=S('minecraft:entity.enderman.teleport', '', 'minecraft:entity.player.attack.sweep'), version='0.6',
      desc='Crouch and cast to set a seal mark where you look; any kunai you throw leaves one too. Cast to flash to the mark closest to where you look and strike whoever stands there. Five marks.'),
    J('hundred_seal', 'Strength of a Hundred Seal', 'medical', 'kage', 'hundred_seal', 'instant', 0, 60, ['ram', 'snake'], 'seal_release', novice=10, master=3,
      params={'heal': 3.0, 'heal_master': 4.0, 'heal_t': 600}, sounds=S('minecraft:block.amethyst_block.chime', '', 'minecraft:block.beacon.activate'), version='0.6',
      desc='Cast to start feeding chakra into the seal on your forehead. Once it holds 100, cast to release Hundred Healings: 30 seconds of steady healing that clears poison.'),
    J('white_snake', 'White Snake Rebirth', 'sage', 'genin', 'white_snake', 'instant', 40, 900, ['snake'], 'power_flex', novice=8, master=2, tags=['sage_snake'],
      params={'heal': 16.0, 'heal_master': 24.0}, sounds=S('minecraft:entity.silverfish.ambient', '', ''), version='0.6',
      desc='Snake Sage art: shed your skin like a serpent. A big heal, every bad effect gone, and you slip out backward.'),
    J('mitotic_regen', 'Mitotic Regeneration', 'sage', 'genin', 'mitotic_regen', 'instant', 50, 900, ['boar', 'snake'], 'seal_release', novice=10, master=3, tags=['sage_slug'],
      params={'heal': 14.0, 'heal_master': 20.0, 'radius': 8.0, 'regen_t': 160}, sounds=S('minecraft:entity.slime.squish', '', 'minecraft:block.beacon.activate'), version='0.6',
      desc='Slug Sage art: your cells split and knit. A large heal for you and a smaller one for every ally near you.'),
]
RARE_JUTSU += [
    J('dust_cube', 'Detachment of the Primitive World', 'rare', 'jonin', 'dust_cube', 'charge', 80, 800, ['ox', 'ram', 'dragon'], 'orb_hold', novice=12, master=3, charge=30,
      requires={'rare': 'dust_release', 'rare_stage': 1},
      params={'half': 2.0, 'half_master': 3.0, 'damage': 30.0, 'damage_master': 44.0, 'speed': 1.2, 'range': 40},
      sounds=S('minecraft:block.beacon.power_select', 'minecraft:block.beacon.ambient', 'minecraft:block.glass.break'), version='0.6',
      desc='A tiny glowing cube forms between your hands, flies out and swells. Everything inside it, earth and enemy, is torn apart. The ground knits back later.'),
    J('primitive_world', 'Detachment of the Primitive World: Full Cube', 'rare', 'kage', 'dust_cube', 'charge', 140, 1600, ['ox', 'ram', 'dragon', 'tiger'], 'orb_hold', novice=14, master=4, charge=50,
      requires={'rare': 'dust_release', 'rare_stage': 2},
      params={'half': 4.0, 'half_master': 5.0, 'damage': 50.0, 'damage_master': 70.0, 'speed': 1.0, 'range': 50},
      sounds=S('minecraft:block.beacon.power_select', 'minecraft:block.beacon.ambient', 'minecraft:block.glass.break'), version='0.6',
      desc='The full cube: a much larger field of erasure. Capped by the server\'s terrain setting.'),
]
RARES.update({
    'dust_release': ({'tier': 'mythic', 'weight': 2, 'version': '0.6', 'palette': {'mid': '#e8eef2', 'light': '#ffffff', 'dark': '#7a8a96', 'accent': '#a0e0ff'},
                      'stages': [{'rank': 'jonin', 'jutsu': ['dust_cube']}, {'rank': 'kage', 'jutsu': ['primitive_world']}]}, 'Dust Release'),
})


# ---------------------------------------------------------------- 0.7: Fourth Great Ninja War, part 1
ALL_BEASTS = ['bijuu_shukaku', 'bijuu_gyuki', 'bijuu_kurama', 'bijuu_matatabi', 'bijuu_isobu', 'bijuu_son_goku', 'bijuu_kokuo', 'bijuu_saiken', 'bijuu_chomei']
JUTSU += [
    J('kamui', 'Kamui', 'mangekyo', 'genin', 'kamui', 'instant', 40, 300, [], 'point_forward', signless=0, tags=['mangekyo_kamui'],
      params={'range': 24, 'hold_t': 200, 'hold_t_master': 300, 'phase_t': 60, 'phase_t_master': 90, 'damage': 18.0, 'damage_master': 28.0, 'eyesight': 5},
      sounds=S('minecraft:entity.enderman.teleport', 'minecraft:block.portal.ambient', ''), version='0.7',
      desc='Space twists around your eye. Look at a foe to swirl them away into the Kamui void for a while; crouch to phase out and let attacks pass through you.'),
    J('kotoamatsukami', 'Kotoamatsukami', 'mangekyo', 'genin', 'kotoamatsukami', 'instant', 60, 1800, [], 'point_forward', signless=0, tags=['mangekyo_kotoamatsukami'],
      params={'range': 16, 'turn_t': 1200, 'turn_t_master': 1800, 'stun_t': 60, 'stun_t_master': 100, 'eyesight': 20}, sounds=MS, version='0.7',
      desc='The rarest genjutsu: rewrite a mind. A creature or lesser ninja fights for you for a minute; a player loses their bearings and their target.'),
    J('impure_world', 'Impure World Reincarnation', 'none', 'jonin', 'impure_world', 'instant', 80, 2400, ['tiger', 'snake', 'dog', 'dragon'], 'seal_release', novice=20, master=6,
      tags=['forbidden'], params={'life_t': 1200, 'life_t_master': 1800},
      sounds=S('minecraft:block.sculk_shrieker.shriek', '', 'minecraft:block.gravel.break'), version='0.7',
      desc='Forbidden. Burn a Soul Coffin to raise the echo of a boss you have beaten. It fights beside you for a minute, then crumbles. Not allowed in the ranked arena.'),
    J('tailed_beast_mode', 'Full Tailed Beast Mode', 'bijuu', 'genin', 'tailed_beast', 'instant', 150, 4800, ['ram', 'tiger', 'dragon'], 'sky_call', novice=20, master=8,
      tags=ALL_BEASTS + ['bond_3'], params={'life_t': 2400, 'scale': 2.4}, sounds=BEAST, version='0.7',
      desc='Your beast trusts you fully: become it at its true size for two minutes, far tougher, with a full Tailed Beast Bomb. Earned by facing your dark self in the Mindscape.'),
]


# ---------------------------------------------------------------- 0.8: Fourth Great Ninja War, part 2
RARE_JUTSU += [
    J('almighty_push', 'Almighty Push', 'rare', 'chunin', 'almighty_push', 'charge', 60, 500, [], 'palm_push', signless=0, charge=30,
      requires={'rare': 'rinnegan', 'rare_stage': 1}, params={'radius': 6.0, 'radius_master': 9.0, 'damage': 14.0, 'damage_master': 22.0, 'knock': 3.0},
      sounds=S('minecraft:entity.breeze.wind_burst', 'minecraft:block.beacon.ambient', 'minecraft:entity.generic.explode'), version='0.8',
      desc='Deva Path. Hold to gather, release to throw away everything around you. A full charge at high mastery tears a crater that fills back in later.'),
    J('universal_pull', 'Universal Pull', 'rare', 'chunin', 'universal_pull', 'instant', 40, 300, [], 'point_forward', signless=0,
      requires={'rare': 'rinnegan', 'rare_stage': 1}, params={'range': 18.0, 'range_master': 26.0, 'cone': 25.0},
      sounds=S('minecraft:entity.enderman.teleport', '', ''), version='0.8',
      desc='Deva Path. Reach out and drag whatever you look at straight to you. Giants only budge.'),
    J('asura_path', 'Asura Path', 'rare', 'jonin', 'asura_path', 'instant', 60, 600, [], 'throw_overhand', signless=0,
      requires={'rare': 'rinnegan', 'rare_stage': 2}, params={'count': 5, 'count_master': 8, 'damage': 9.0, 'damage_master': 13.0, 'range': 36.0, 'blast': 2.2},
      sounds=S('minecraft:entity.firework_rocket.launch', '', 'minecraft:entity.generic.explode'), version='0.8',
      desc='Asura Path. Your arm opens into a launcher: a spread of blocky missiles that bend toward your target.'),
    J('human_path', 'Human Path', 'rare', 'jonin', 'human_path', 'instant', 50, 700, [], 'palm_hold', signless=0,
      requires={'rare': 'rinnegan', 'rare_stage': 2}, params={'reach': 4.0, 'damage': 16.0, 'damage_master': 24.0, 'drain': 40.0},
      sounds=S('minecraft:block.sculk_shrieker.shriek', '', ''), version='0.8',
      desc='Human Path. Lay a hand on a foe and pull at their soul: heavy damage and a big drain of their chakra.'),
    J('animal_path', 'Animal Path', 'rare', 'jonin', 'animal_path', 'instant', 60, 1200, ['boar', 'dog', 'bird', 'monkey', 'ram'], 'seal_release', novice=10, master=3,
      requires={'rare': 'rinnegan', 'rare_stage': 2}, params={'life_t': 600, 'life_t_master': 900},
      sounds=S('minecraft:entity.evoker.prepare_summon', '', ''), version='0.8',
      desc='Animal Path. Summon ringed-eye beasts to fight at your side for a while.'),
    J('preta_path', 'Preta Path', 'rare', 'kage', 'preta_path', 'toggle', 0, 200, [], 'palm_hold', signless=0, per_s=4.0,
      requires={'rare': 'rinnegan', 'rare_stage': 3}, sounds=S('minecraft:block.beacon.activate', 'minecraft:block.beacon.ambient', 'minecraft:block.beacon.deactivate'), version='0.8',
      desc='Preta Path. While it\'s up, jutsu that hit you are drunk in: no damage, chakra back instead.'),
    J('naraka_path', 'Naraka Path', 'rare', 'kage', 'naraka_path', 'instant', 70, 1800, ['ox', 'snake'], 'sky_call', novice=10, master=3,
      requires={'rare': 'rinnegan', 'rare_stage': 3}, params={'heal': 30.0, 'heal_master': 44.0},
      sounds=S('minecraft:block.respawn_anchor.charge', '', ''), version='0.8',
      desc='Naraka Path. A crowned king rises from the ground behind you and mends you and the allies around you.'),
    J('wood_golem', 'Wood Golem', 'rare', 'kage', 'wood_golem', 'instant', 120, 1800, ['ox', 'snake', 'tiger', 'dragon'], 'sky_call', novice=16, master=5,
      requires={'rare': 'wood_release', 'rare_stage': 4}, params={'radius': 4.0, 'radius_master': 5.5, 'damage': 26.0, 'damage_master': 36.0},
      sounds=S('minecraft:block.wood.place', '', 'minecraft:entity.generic.explode'), version='0.8',
      desc='A giant of logs rises behind you and brings its fist down where you look.'),
    J('thousand_arms', 'Thousand-Armed Kannon', 'rare', 'kage', 'thousand_arms', 'instant', 200, 3600, ['ox', 'snake', 'tiger', 'dragon', 'ram'], 'sky_call', novice=20, master=6,
      requires={'rare': 'wood_release', 'rare_stage': 4}, params={'area': 10.0, 'hits': 14, 'hits_master': 22, 'damage': 10.0, 'damage_master': 14.0},
      sounds=S('minecraft:block.wood.place', 'minecraft:block.bamboo_wood.step', 'minecraft:entity.generic.explode'), version='0.8',
      desc='A towering wooden statue with countless hands: a rain of palms hammers the field ahead.'),
]
JUTSU += [
    J('gate_8', 'Eight Gates: Gate of Death', 'taijutsu', 'kage', 'gate_8', 'instant', 0, 72000, [], 'power_flex', signless=0, tags=['strong_fist'],
      requires={'mastery_tier': {'gate_7': 2}}, params={'speed': 0.8, 'damage': 1.5, 'life_t': 300},
      sounds=S('minecraft:entity.warden.heartbeat', 'minecraft:block.fire.ambient', 'minecraft:entity.wither.spawn'), version='0.8',
      desc='The last gate. Red steam, huge speed and strength for 15 seconds. When it closes you drop to 1 HP and can\'t use taijutsu for 10 minutes. Unlocks Night Guy.'),
    J('night_guy', 'Night Guy', 'taijutsu', 'kage', 'night_guy', 'instant', 0, 72000, [], 'rising_kick', signless=0, tags=['strong_fist'],
      requires={'mastery_tier': {'gate_8': 1}}, params={'damage': 60.0, 'damage_master': 90.0, 'length': 24.0},
      sounds=S('minecraft:entity.player.attack.strong', 'minecraft:entity.breeze.wind_burst', 'minecraft:entity.generic.explode'), version='0.8',
      desc='Only with the eighth gate open. One kick that bends space down a straight line. A player hit is left at 1 HP, never killed.'),
    J('reaper_seal', 'Reaper Death Seal', 'none', 'kage', 'reaper_seal', 'instant', 100, 36000, ['snake', 'boar', 'ram', 'hare', 'dog', 'rat', 'bird', 'horse', 'snake'], 'seal_release',
      novice=30, master=10, tags=['fuinjutsu', 'forbidden'], params={'range': 8.0, 'boss_cut': 0.4},
      sounds=S('minecraft:block.sculk_shrieker.shriek', 'minecraft:ambient.soul_sand_valley.mood', 'minecraft:entity.wither.death'), version='0.8',
      desc='Forbidden. A death god looms behind you and tears out part of a foe\'s soul. A boss loses 40% of its health; a player is left at 1 HP with chakra sealed. It costs your life. Not allowed in the ranked arena.'),
]
RARES.update({
    'rinnegan': ({'tier': 'mythic', 'weight': 1, 'version': '0.8', 'palette': {'mid': '#b8a0e8', 'light': '#e8e0ff', 'dark': '#3a2a5a', 'accent': '#7a5ac8'},
                  'stages': [{'rank': 'chunin', 'jutsu': ['almighty_push', 'universal_pull']}, {'rank': 'jonin', 'jutsu': ['asura_path', 'human_path', 'animal_path']},
                             {'rank': 'kage', 'jutsu': ['preta_path', 'naraka_path', 'chibaku_tensei']}]}, 'Rinnegan'),
})


# ---------------------------------------------------------------- 0.9: Toward the end
RARE_JUTSU += [
    J('chibaku_tensei', 'Chibaku Tensei', 'rare', 'kage', 'chibaku_tensei', 'charge', 220, 6000, ['ram', 'snake', 'tiger', 'dog', 'ox'], 'sky_call', novice=20, master=6, charge=50,
      requires={'rare': 'rinnegan', 'rare_stage': 3},
      params={'range': 40, 'height': 16, 'radius': 6.0, 'radius_master': 9.0, 'damage': 4.0, 'damage_master': 6.0, 'crush': 30.0, 'crush_master': 44.0, 'life_t': 100},
      sounds=S('minecraft:block.beacon.power_select', 'minecraft:block.respawn_anchor.ambient', 'minecraft:entity.generic.explode'), version='0.9',
      desc='Throw a black core into the sky over your target. It tears the ground loose and drags everyone near it up into a ball of rock, then crushes them. The land heals later.'),
    J('steel_skin', 'Steel Skin', 'rare', 'genin', 'steel_skin', 'toggle', 0, 100, ['ox', 'boar'], 'power_flex', novice=8, master=2, per_s=2.0,
      requires={'rare': 'steel_release', 'rare_stage': 1},
      sounds=S('minecraft:block.anvil.place', '', 'minecraft:block.anvil.land'), version='0.9',
      desc='Your skin turns to dark steel. Stand still and nothing hurts you; on the move you take a third less damage, but you\'re slower.'),
    J('steel_limbs', 'Steel Limbs', 'rare', 'chunin', 'steel_limbs', 'instant', 40, 600, ['ox', 'tiger'], 'power_flex', novice=8, master=2,
      requires={'rare': 'steel_release', 'rare_stage': 2}, params={'damage': 5.0, 'damage_master': 8.0, 'life_t': 400, 'life_t_master': 600},
      sounds=S('minecraft:block.anvil.use', '', ''), version='0.9',
      desc='Your arms and legs harden into steel for a while: much heavier blows that throw foes back, and more armor.'),
    J('steel_spear', 'Steel Spear Kick', 'rare', 'jonin', 'steel_spear', 'instant', 50, 500, [], 'rising_kick', signless=0,
      requires={'rare': 'steel_release', 'rare_stage': 3}, params={'range': 10.0, 'range_master': 14.0, 'damage': 22.0, 'damage_master': 32.0},
      sounds=S('minecraft:entity.player.attack.strong', '', 'minecraft:block.anvil.land'), version='0.9',
      desc='A straight lunge that drives a steel leg through the first foe in the way and launches them.'),
]
RARES.update({
    'steel_release': ({'tier': 'legendary', 'weight': 4, 'version': '0.9', 'palette': {'mid': '#5a6068', 'light': '#c8d0d8', 'dark': '#1a1c22', 'accent': '#8a96a8'},
                       'stages': [{'rank': 'genin', 'jutsu': ['steel_skin']}, {'rank': 'chunin', 'jutsu': ['steel_limbs']}, {'rank': 'jonin', 'jutsu': ['steel_spear']}]}, 'Steel Release'),
})


# ---------------------------------------------------------------- 1.0: the last arc
JUTSU += [
    J('six_paths_mode', 'Six Paths Sage Mode', 'sage', 'kage', 'six_paths_mode', 'instant', 200, 12000, ['ram', 'tiger', 'dragon'], 'sky_call', novice=12, master=4, tags=['six_paths'],
      params={'life_t': 1200}, sounds=S('minecraft:block.beacon.activate', '', 'minecraft:block.beacon.deactivate'), version='1.0',
      desc='The power of the first sage: for a minute you fly, shrug off blows, hit far harder and carry nine black orbs. One holder per world, earned by bringing down the Horned Empress as a jinchuriki who knows Sage Mode.'),
    J('truth_orbs', 'Truth-Seeking Balls', 'sage', 'kage', 'truth_orbs', 'instant', 30, 100, [], 'throw_overhand', signless=0, tags=['six_paths'],
      params={'need_six': 1, 'count': 3, 'count_master': 5, 'damage': 10.0, 'damage_master': 14.0, 'range': 32, 'root_t': 20},
      sounds=S('minecraft:entity.ender_eye.launch', '', ''), version='1.0', desc='In Six Paths Sage Mode: fling black orbs that bend toward your target, pass through, and pin what they hit.'),
    J('six_rasengan', 'Six Paths Rasengan', 'sage', 'kage', 'six_rasengan', 'instant', 60, 400, [], 'orb_thrust', signless=0, tags=['six_paths'],
      params={'radius': 3.0, 'radius_master': 4.5, 'damage': 34.0, 'damage_master': 48.0, 'reach': 5},
      sounds=S('minecraft:entity.breeze.wind_burst', '', 'minecraft:entity.generic.explode'), version='1.0', desc='In Six Paths Sage Mode: a spiralling sphere ringed with black orbs, driven into whatever is in front of you.'),
    J('six_heal', 'Six Paths Healing', 'sage', 'kage', 'six_heal', 'instant', 40, 300, [], 'palm_hold', signless=0, tags=['six_paths'],
      params={'heal': 20.0, 'heal_master': 30.0, 'range': 16}, sounds=S('minecraft:block.amethyst_block.chime', '', ''), version='1.0',
      desc='In Six Paths Sage Mode: mend the player you look at (or yourself) and clear every bad effect.'),
]
RARE_JUTSU += [
    J('tenseigan_orbs', 'Tenseigan: Truth-Seeking Balls', 'rare', 'chunin', 'truth_orbs', 'instant', 40, 300, [], 'throw_overhand', signless=0,
      requires={'rare': 'tenseigan', 'rare_stage': 1}, params={'count': 2, 'count_master': 4, 'damage': 8.0, 'damage_master': 12.0, 'range': 28, 'root_t': 15},
      sounds=S('minecraft:entity.ender_eye.launch', '', ''), version='1.0', desc='Black orbs that bend toward your target, pass through, and pin what they hit.'),
    J('tenseigan_gravity', 'Tenseigan: Gravity Well', 'rare', 'jonin', 'tenseigan_gravity', 'instant', 70, 700, ['ram', 'dog'], 'orb_hold', novice=10, master=3,
      requires={'rare': 'tenseigan', 'rare_stage': 2}, params={'range': 16, 'radius': 9.0, 'radius_master': 12.0, 'damage': 16.0, 'damage_master': 24.0},
      sounds=S('minecraft:block.respawn_anchor.charge', '', 'minecraft:entity.generic.explode'), version='1.0', desc='Bend gravity at a point: foes are dragged in for a moment, then thrown out hard.'),
    J('tenseigan_mode', 'Tenseigan Chakra Mode', 'rare', 'kage', 'tenseigan_mode', 'toggle', 0, 600, ['ram', 'tiger'], 'power_flex', novice=10, master=3, per_s=3.0,
      requires={'rare': 'tenseigan', 'rare_stage': 3}, params={'fire_t': 40},
      sounds=S('minecraft:block.beacon.activate', 'minecraft:block.beacon.ambient', 'minecraft:block.beacon.deactivate'), version='1.0',
      desc='A golden cloak: you fall slowly, move faster, and an orb flies at your nearest foe every two seconds.'),
    J('jogan_sight', 'Jogan Sight', 'rare', 'chunin', 'jogan_sight', 'toggle', 0, 100, [], 'point_forward', signless=0, per_s=1.0,
      requires={'rare': 'jogan', 'rare_stage': 1}, params={'radius': 32.0, 'radius_master': 48.0},
      sounds=S('minecraft:block.amethyst_block.chime', '', ''), version='1.0', desc='Your eye sees through everything: every creature around you shows through walls, and the dark is clear.'),
    J('rift_step', 'Rift Step', 'rare', 'jonin', 'rift_step', 'instant', 40, 160, [], 'point_forward', signless=0,
      requires={'rare': 'jogan', 'rare_stage': 2}, params={'range': 16.0, 'range_master': 26.0},
      sounds=S('minecraft:entity.enderman.teleport', '', ''), version='1.0', desc='Open a crack in space and step through it to where you look, walls or not.'),
    J('rift_gate', 'Rift Gate', 'rare', 'kage', 'rift_gate', 'instant', 100, 1800, ['ox', 'dragon', 'ram'], 'seal_release', novice=12, master=4,
      requires={'rare': 'jogan', 'rare_stage': 3}, params={'range': 48.0, 'range_master': 64.0, 'life_t': 200, 'life_t_master': 300},
      sounds=S('minecraft:block.portal.trigger', 'minecraft:block.portal.ambient', ''), version='1.0',
      desc='Two linked rifts: one in front of you, one where you look. Anyone who walks into one steps out of the other.'),
]
RARES.update({
    'tenseigan': ({'tier': 'mythic', 'weight': 1, 'version': '1.0', 'palette': {'mid': '#7ac8ff', 'light': '#e8f6ff', 'dark': '#1a3a6a', 'accent': '#f0d060'},
                   'stages': [{'rank': 'chunin', 'jutsu': ['tenseigan_orbs']}, {'rank': 'jonin', 'jutsu': ['tenseigan_gravity']}, {'rank': 'kage', 'jutsu': ['tenseigan_mode']}]}, 'Tenseigan'),
    'jogan': ({'tier': 'mythic', 'weight': 1, 'version': '1.0', 'palette': {'mid': '#5a9aff', 'light': '#e0ecff', 'dark': '#14204a', 'accent': '#a0f0ff'},
               'stages': [{'rank': 'chunin', 'jutsu': ['jogan_sight']}, {'rank': 'jonin', 'jutsu': ['rift_step']}, {'rank': 'kage', 'jutsu': ['rift_gate']}]}, 'Jogan'),
})


# ---------------------------------------------------------------- 1.1: the next generation
JUTSU += [
    J('karma_absorb', 'Karma: Absorb', 'none', 'jonin', 'karma_absorb', 'toggle', 0, 200, [], 'palm_hold', signless=0, per_s=3.0, tags=['karma'],
      sounds=S('minecraft:block.beacon.activate', 'minecraft:block.beacon.ambient', 'minecraft:block.beacon.deactivate'), version='1.1',
      desc='The seal opens in your palm: jutsu that hit you are drunk in and stored instead of hurting you. Blows still land.'),
    J('karma_release', 'Karma: Release', 'none', 'jonin', 'karma_release', 'instant', 30, 200, [], 'palm_push', signless=0, tags=['karma'],
      params={'damage': 10.0, 'damage_master': 14.0, 'ratio': 1.2, 'range': 24.0, 'range_master': 32.0},
      sounds=S('minecraft:entity.warden.sonic_boom', '', ''), version='1.1',
      desc='Fire everything your Karma has stored as one beam, a little stronger than it came in.'),
    J('karma_mark', 'Karma Mark', 'none', 'jonin', 'karma_mark', 'instant', 60, 1800, ['ram', 'tiger'], 'power_flex', novice=8, master=2, tags=['karma'],
      params={'life_t': 600, 'life_t_master': 800}, sounds=S('minecraft:entity.wither.ambient', '', ''), version='1.1',
      desc='Let the seal spread over your body: thirty seconds of more strength, speed and jump, then a short weakness.'),
]
RARE_JUTSU += [
    J('iron_spikes', 'Iron Sand: Spike Line', 'rare', 'genin', 'iron_spikes', 'instant', 30, 160, ['ox', 'dog'], 'ground_slam', novice=8, master=2,
      requires={'rare': 'iron_sand', 'rare_stage': 1}, params={'range': 12.0, 'range_master': 18.0, 'damage': 9.0, 'damage_master': 14.0},
      sounds=S('minecraft:block.chain.place', '', ''), version='1.1', desc='Black iron sand bursts out of the ground in a straight line of spikes.'),
    J('iron_arm', 'Iron Sand: Giant Arm', 'rare', 'chunin', 'iron_arm', 'instant', 50, 300, ['ox', 'tiger'], 'slash_wide', novice=8, master=2,
      requires={'rare': 'iron_sand', 'rare_stage': 2}, params={'reach': 7.0, 'reach_master': 9.0, 'damage': 15.0, 'damage_master': 22.0},
      sounds=S('minecraft:block.chain.break', '', 'minecraft:entity.player.attack.sweep'), version='1.1', desc='The sand forms a huge black arm that sweeps everything in front of you aside.'),
    J('iron_wall', 'Iron Sand: Wall', 'rare', 'jonin', 'iron_wall', 'instant', 40, 400, ['ox'], 'palm_push', novice=6, master=2,
      requires={'rare': 'iron_sand', 'rare_stage': 3}, params={'width': 5, 'width_master': 7, 'height': 4, 'life_t': 200, 'life_t_master': 300},
      sounds=S('minecraft:block.chain.place', '', ''), version='1.1', desc='A wall of black iron rises in front of you for a while.'),
    J('purple_bolt', 'Purple Lightning', 'rare', 'genin', 'purple_bolt', 'instant', 30, 120, ['ox', 'hare'], 'point_forward', novice=6, master=2,
      requires={'rare': 'purple_lightning', 'rare_stage': 1}, params={'range': 22.0, 'range_master': 30.0, 'damage': 11.0, 'damage_master': 16.0},
      sounds=S('minecraft:entity.lightning_bolt.impact', '', ''), version='1.1', desc='A straight bolt of purple lightning from your fingertip. It slows what it hits.'),
    J('lightning_hound', 'Purple Lightning Hound', 'rare', 'chunin', 'lightning_hound', 'instant', 45, 300, ['ox', 'hare', 'dog'], 'throw_overhand', novice=8, master=2,
      requires={'rare': 'purple_lightning', 'rare_stage': 2}, params={'range': 28.0, 'range_master': 36.0, 'damage': 16.0, 'damage_master': 22.0, 'stun_t': 30},
      sounds=S('minecraft:entity.wolf.growl', '', 'minecraft:entity.lightning_bolt.impact'), version='1.1', desc='A hound of purple lightning runs low along the ground, hunts your target and pins it.'),
    J('purple_storm', 'Purple Lightning Storm', 'rare', 'jonin', 'purple_storm', 'instant', 80, 700, ['ox', 'hare', 'dragon'], 'sky_call', novice=10, master=3,
      requires={'rare': 'purple_lightning', 'rare_stage': 3}, params={'range': 28, 'radius': 8, 'bolts': 5, 'bolts_master': 8, 'damage': 12.0, 'damage_master': 16.0},
      sounds=S('minecraft:item.trident.thunder', '', 'minecraft:entity.lightning_bolt.impact'), version='1.1', desc='Bolts rain down on the foes around where you point, each marked on the ground a moment before.'),
]
RARES.update({
    'iron_sand': ({'tier': 'legendary', 'weight': 4, 'version': '1.1', 'palette': {'mid': '#2a2a30', 'light': '#6a6a78', 'dark': '#0a0a0e', 'accent': '#a07ad0'},
                   'stages': [{'rank': 'genin', 'jutsu': ['iron_spikes']}, {'rank': 'chunin', 'jutsu': ['iron_arm']}, {'rank': 'jonin', 'jutsu': ['iron_wall']}]}, 'Iron Sand'),
    'purple_lightning': ({'tier': 'rare', 'weight': 10, 'version': '1.1', 'palette': {'mid': '#8a4ae0', 'light': '#e0c8ff', 'dark': '#2a0a4a', 'accent': '#ffffff'},
                          'stages': [{'rank': 'genin', 'jutsu': ['purple_bolt']}, {'rank': 'chunin', 'jutsu': ['lightning_hound']}, {'rank': 'jonin', 'jutsu': ['purple_storm']}]}, 'Purple Lightning'),
})


# ---------------------------------------------------------------- 1.1 polish: roster gaps from the GDD
JUTSU += [
    J('chakra_scalpel', 'Chakra Scalpel', 'medical', 'chunin', 'scalpel', 'instant', 20, 120, ['ram'], 'palm_push', novice=6, master=1, signless=2, tags=['melee'],
      params={'range': 3.5, 'damage': 7.0, 'damage_master': 12.0, 'cut_t': 100, 'cut_t_master': 180},
      sounds=S('minecraft:item.trident.hit', '', ''), version='1.1',
      desc='A blade of chakra on your fingertips cuts the muscle under the skin. The target is left weak and slow.'),
    J('shadow_shuriken', 'Shadow Shuriken', 'none', 'genin', 'shadow_shuriken', 'instant', 15, 140, ['tiger'], 'throw_overhand', novice=6, master=1, signless=3,
      params={'range': 26.0, 'range_master': 34.0, 'damage': 7.0, 'damage_master': 11.0, 'hidden_mult': 0.8},
      sounds=S('minecraft:entity.player.attack.sweep', 'minecraft:entity.arrow.shoot', ''), version='1.1',
      desc='A big shuriken with a second one hidden in its shadow. The hidden one strikes a moment after the first.'),
    J('tree_binding_death', 'Tree Binding Death', 'genjutsu', 'jonin', 'tree_bind', 'instant', 45, 500, ['ram', 'snake', 'boar'], 'point_forward', novice=10, master=3,
      params={'range': 18.0, 'range_master': 24.0, 'life_t': 70, 'life_t_master': 110, 'damage': 2.0, 'damage_master': 3.5},
      sounds=S('minecraft:block.rooted_dirt.place', '', ''), version='1.1',
      desc='Your target sees a tree grow around them and cannot move while its branches squeeze.'),
    J('sea_of_shadows', 'Sea of Shadows', 'genjutsu', 'jonin', 'sea_shadows', 'instant', 50, 600, ['snake', 'tiger', 'ox', 'ram'], 'seal_release', novice=12, master=3,
      params={'radius': 8.0, 'radius_master': 12.0, 'life_t': 100, 'life_t_master': 160, 'damage': 2.0, 'damage_master': 4.0},
      sounds=S('minecraft:entity.warden.emerge', '', ''), version='1.1',
      desc='Everyone around you sinks into a black sea. Mobs panic and lose track of you; players go dark and slow.'),
    J('barrier_formation', 'Barrier Formation', 'none', 'jonin', 'barrier_box', 'instant', 60, 900, ['snake', 'ram', 'tiger', 'boar'], 'seal_release', novice=12, master=3,
      tags=['fuinjutsu'], params={'radius': 5, 'radius_master': 7, 'height': 5, 'life_t': 240, 'life_t_master': 400},
      sounds=S('minecraft:block.amethyst_block.resonate', '', ''), version='1.1',
      desc='A square barrier of violet walls rises around you. Nothing walks in or out until it fades.'),
]
RARE_JUTSU += [
    J('tomoe_genjutsu', 'Sharingan: Three Tomoe', 'rare', 'jonin', 'tomoe_genjutsu', 'instant', 30, 400, [], 'point_forward', signless=0,
      requires={'rare': 'sharingan', 'rare_stage': 3}, params={'range': 20.0, 'range_master': 28.0, 'life_t': 50, 'life_t_master': 90},
      sounds=S('minecraft:block.beacon.power_select', '', ''), version='1.1',
      desc='The third tomoe turns. Whoever meets your eyes freezes, sick and half-blind.'),
    J('vacuum_palm', 'Eight Trigrams Vacuum Palm', 'rare', 'chunin', 'vacuum_palm', 'instant', 25, 160, [], 'palm_push', signless=0,
      requires={'rare': 'byakugan', 'rare_stage': 2}, params={'range': 14.0, 'range_master': 20.0, 'damage': 9.0, 'damage_master': 14.0, 'knock': 2.4, 'knock_master': 3.2},
      sounds=WIND, version='1.1', desc='A palm strike sends a wall of air down the line, hitting everything in its path.'),
    J('twin_lion_fists', 'Twin Lion Fists', 'rare', 'jonin', 'twin_lion', 'instant', 45, 500, [], 'palm_push', signless=0, tags=['melee'],
      requires={'rare': 'byakugan', 'rare_stage': 3}, params={'range': 4.5, 'damage': 11.0, 'damage_master': 17.0, 'seal_t': 120, 'seal_t_master': 200, 'drain': 25.0},
      sounds=S('minecraft:entity.ravager.roar', '', 'minecraft:entity.player.attack.strong'), version='1.1',
      desc='Fists cloaked in lion-shaped chakra. Two blows that weaken the target and drain a shinobi\'s chakra.'),
    J('clematis_dance', 'Dance of the Clematis', 'rare', 'jonin', 'clematis', 'instant', 50, 500, [], 'rising_kick', signless=0, tags=['melee'],
      requires={'rare': 'dead_bone_pulse', 'rare_stage': 3}, params={'range': 14.0, 'radius': 3.0, 'radius_master': 4.0, 'damage': 18.0, 'damage_master': 26.0},
      sounds=S('minecraft:entity.skeleton.ambient', '', 'minecraft:block.bone_block.break'), version='1.1',
      desc='Leap high and come down with a bone spear, driving spikes out of the ground where you land.'),
    J('c2_dragon', 'C2 Dragon', 'rare', 'kage', 'c2_dragon', 'instant', 80, 900, ['ram'], 'sky_call', novice=10, master=2,
      requires={'rare': 'explosion_release', 'rare_stage': 4}, params={'range': 30.0, 'bombs': 3, 'bombs_master': 5, 'radius': 3.5, 'damage': 14.0, 'damage_master': 20.0},
      sounds=S('minecraft:entity.ender_dragon.flap', '', 'minecraft:entity.generic.explode'), version='1.1',
      desc='A clay dragon rises over you and drops bombs on wherever you look.'),
    J('wood_clone', 'Wood Clone', 'rare', 'chunin', 'shadow_clone', 'instant', 40, 400, ['snake'], 'seal_release', novice=8, master=2,
      requires={'rare': 'wood_release', 'rare_stage': 2}, params={'count': 1, 'count_master': 2, 'life_t': 1200, 'life_t_master': 1800, 'damage': 6.0, 'damage_master': 8.0},
      sounds=S('minecraft:block.wood.place', '', ''), version='1.1',
      desc='A clone grown from wood fights beside you and lasts far longer than a shadow clone.'),
]

# ---------------------------------------------------------------- 1.3: the Puppet Master path (taught by the Sensei)
CHAIN = S('minecraft:block.chain.place', '', 'minecraft:block.chain.hit')
JUTSU += [
    J('puppet_technique', 'Puppet Technique', 'none', 'genin', 'puppet_summon', 'toggle', 25, 200, ['ram'], 'palm_hold', per_s=2, novice=6, master=2,
      tags=['puppet'], sounds=CHAIN, version='1.3',
      desc='Raise your Battle Puppet on chakra threads. It fights whatever you fight while you hold the threads. Two puppets at Expert.'),
    J('chakra_threads', 'Chakra Threads', 'none', 'genin', 'chakra_threads', 'instant', 15, 120, [], 'point_forward', signless=0,
      tags=['puppet'], params={'damage': 3.0, 'damage_master': 5.0}, sounds=S('minecraft:entity.fishing_bobber.retrieve', '', ''), version='1.3',
      desc='Fire threads at whoever you aim at and yank them to you, slowed. Your puppets turn on them too.'),
    J('poison_mist_puppet', 'Puppet: Poison Mist', 'none', 'chunin', 'puppet_poison', 'instant', 35, 400, ['snake'], 'point_forward', novice=6, master=2,
      tags=['puppet'], params={'radius': 4.0, 'radius_master': 5.5, 'damage': 1.5, 'damage_master': 2.5}, sounds=S('minecraft:block.brewing_stand.brew', '', ''), version='1.3',
      desc='Every puppet you have out vents poison gas around itself for four seconds.'),
    J('iron_maiden', 'Puppet: Iron Maiden', 'none', 'chunin', 'puppet_maiden', 'instant', 40, 500, ['tiger', 'snake'], 'palm_hold', novice=8, master=3,
      tags=['puppet'], params={'damage': 4.0, 'damage_master': 6.0}, sounds=S('minecraft:block.iron_door.close', '', ''), version='1.3',
      desc='Each puppet snaps shut around the nearest enemy, trapping it and stabbing four times.'),
    J('puppet_army', 'Puppet Army', 'none', 'jonin', 'puppet_army', 'instant', 90, 1800, ['boar', 'dog', 'ram'], 'sky_call', novice=12, master=4,
      tags=['puppet'], params={'count': 4, 'count_master': 6, 'life_t': 600}, sounds=CHAIN, version='1.3',
      desc='Raise a squad of temporary puppets for thirty seconds. They fight beside your own puppet.'),
]

def _add_stage(rare, rank, jid):
    stages = RARES[rare][0]['stages']
    for st in stages:
        if st['rank'] == rank:
            st['jutsu'].append(jid)
            return
    stages.append({'rank': rank, 'jutsu': [jid]})

for _r, _rank, _j in (('sharingan', 'jonin', 'tomoe_genjutsu'), ('byakugan', 'chunin', 'vacuum_palm'), ('byakugan', 'jonin', 'twin_lion_fists'),
                      ('dead_bone_pulse', 'jonin', 'clematis_dance'), ('explosion_release', 'kage', 'c2_dragon'), ('wood_release', 'chunin', 'wood_clone')):
    _add_stage(_r, _rank, _j)

def main():
    os.makedirs(os.path.join(DATA, 'jutsu'), exist_ok=True); os.makedirs(os.path.join(DATA, 'rare_ability'), exist_ok=True)
    for f in os.listdir(os.path.join(DATA, 'jutsu')): os.remove(os.path.join(DATA, 'jutsu', f))
    lang = json.load(open(BASE))
    for d, name, desc in JUTSU + RARE_JUTSU:
        json.dump(d, open(os.path.join(DATA, 'jutsu', d['id'] + '.json'), 'w'), indent=2)
        lang['jutsu.shinobipath.' + d['id']] = name
        lang['jutsu.shinobipath.' + d['id'] + '.desc'] = desc
    for rid, (r, name) in RARES.items():
        json.dump({'id': rid, **r}, open(os.path.join(DATA, 'rare_ability', rid + '.json'), 'w'), indent=2)
        lang['rare.shinobipath.' + rid] = name
    os.makedirs(os.path.dirname(LANG), exist_ok=True)
    json.dump(lang, open(LANG, 'w'), indent=2, ensure_ascii=False)
    el = sum(1 for d, _, _ in JUTSU if d['category'] in ('fire', 'wind', 'lightning', 'water', 'earth'))
    print('jutsu %d (elemental %d incl. Chidori), rare jutsu %d, rare abilities %d' % (len(JUTSU), el, len(RARE_JUTSU), len(RARES)))

if __name__ == '__main__':
    main()
