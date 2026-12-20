"""Cast clips for Shinobi Path (Epic Fight biped). Edit here, then run: python3 tools/anim/ef_anim.py

Units (see ef_anim.py): ticks at 20/s. K(tick, ease, ...) sets the pose reached AT that tick.
spine S(yaw, lean, side) degrees; arms A(hand, pole, roll, stretch) with the hand target in metres in the chest
frame (X right, Y forward, Z up; chest joint 1.11 m above the feet; mouth about (0, 0.22, 0.30)); legs L(foot).
layer 'upper' = upper body over walk/idle; 'full' = whole body with movement locked for `lock` ticks.
"""
from ef_anim import K, S, R, A, L

REST_R = (0.40, -0.02, -0.285)
REST_L = (-0.40, -0.02, -0.285)
POLE_R = (0.25, -1.0, 0.0)
POLE_L = (-0.25, -1.0, 0.0)
REST = dict(arm_r=A(REST_R, pole=POLE_R, roll=0), arm_l=A(REST_L, pole=POLE_L, roll=0),
            chest=S(0, 0, 0), torso=S(0, 0, 0), head=S(0, 0, 0))
REST_FULL = dict(REST, root=R(off=(0, 0, 0)), leg_r=L((0.125, 0, 0)), leg_l=L((-0.125, 0, 0)))

# hands together in front of the sternum, where the Hand Sign Layer draws the signing hands
SIGN_R = A((0.05, 0.30, 0.02), pole=(0.9, -0.3, -1.0), roll=-60)
SIGN_L = A((-0.05, 0.30, 0.02), pole=(-0.9, -0.3, -1.0), roll=60)
# the release sign held at the mouth (fire jutsu are breathed out)
MOUTH_R = A((0.06, 0.24, 0.24), pole=(0.9, -0.2, -0.8), roll=-70)
MOUTH_L = A((-0.02, 0.24, 0.22), pole=(-0.9, -0.2, -0.8), roll=70)

CLIPS = {
    # ------------------------------------------------------------------ signing (loops while the signs play)
    'hand_signs': dict(layer='upper', length=16, loop=True, phases={'loop': 16}, transition=0.05, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L, chest=S(lean=4), head=S(lean=6)),
        K(4, 'inout', arm_r=A((0.04, 0.31, 0.05), pole=(0.9, -0.3, -1.0), roll=-65), arm_l=A((-0.04, 0.31, 0.05), pole=(-0.9, -0.3, -1.0), roll=65)),
        K(8, 'inout', arm_r=SIGN_R, arm_l=SIGN_L, chest=S(lean=5)),
        K(12, 'inout', arm_r=A((0.05, 0.32, 0.0), pole=(0.9, -0.3, -1.0), roll=-58), arm_l=A((-0.05, 0.32, 0.0), pole=(-0.9, -0.3, -1.0), roll=58)),
        K(16, 'inout', arm_r=SIGN_R, arm_l=SIGN_L, chest=S(lean=4), head=S(lean=6)),
    ]),
    # ------------------------------------------------------------------ fire: breathe out from a sign at the mouth
    'fire_breath': dict(layer='full', length=18, lock=12, phases={'antic': 5, 'contact': 7, 'recovery_end': 18}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(5, 'out', arm_r=MOUTH_R, arm_l=MOUTH_L, chest=S(lean=-14), torso=S(lean=-6), head=S(lean=-18),
          root=R(off=(0, 0, -0.02)), leg_r=L((0.17, -0.10, 0)), leg_l=L((-0.15, 0.12, 0))),
        K(7, 'snap', chest=S(lean=14), torso=S(lean=6), head=S(lean=10), root=R(off=(0, 0, -0.06)),
          arm_r=A((0.10, 0.20, 0.22), pole=(0.9, -0.2, -0.8), roll=-70), arm_l=A((-0.03, 0.20, 0.20), pole=(-0.9, -0.2, -0.8), roll=70)),
        K(12, 'inout', chest=S(lean=10), head=S(lean=8)),
        K(18, 'inout', **REST_FULL),
    ]),
    'fire_stream': dict(layer='upper', length=20, loop=True, phases={'loop': 20}, keys=[
        K(0, arm_r=A((0.10, 0.20, 0.22), pole=(0.9, -0.2, -0.8), roll=-70), arm_l=A((-0.03, 0.20, 0.20), pole=(-0.9, -0.2, -0.8), roll=70),
          chest=S(lean=12), head=S(lean=8)),
        K(10, 'inout', chest=S(lean=14, yaw=3), head=S(lean=10)),
        K(20, 'inout', chest=S(lean=12), head=S(lean=8)),
    ]),
    # ------------------------------------------------------------------ wind and water: palms forward
    'palm_push': dict(layer='full', length=16, lock=10, phases={'antic': 4, 'contact': 6, 'recovery_end': 16}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(4, 'out', arm_r=A((0.28, -0.05, -0.05), pole=(0.6, -0.6, -1.0), roll=-20), arm_l=A((-0.28, -0.05, -0.05), pole=(-0.6, -0.6, -1.0), roll=20),
          chest=S(lean=-6), root=R(off=(0, 0, -0.04)), leg_r=L((0.18, -0.16, 0)), leg_l=L((-0.16, 0.16, 0))),
        K(6, 'snap', arm_r=A((0.13, 0.55, 0.0), pole=(0.8, -0.2, -1.0), roll=-85, stretch=1.08, frame='reach'),
          arm_l=A((-0.13, 0.55, 0.0), pole=(-0.8, -0.2, -1.0), roll=85, stretch=1.08, frame='reach'), chest=S(lean=10), head=S(lean=-4),
          root=R(off=(0, 0, -0.07))),
        K(9, 'back', arm_r=A((0.13, 0.54, 0.0), stretch=1.0, frame='reach'), arm_l=A((-0.13, 0.54, 0.0), stretch=1.0, frame='reach')),
        K(16, 'inout', **REST_FULL),
    ]),
    'palm_hold': dict(layer='upper', length=20, loop=True, phases={'loop': 20}, keys=[
        K(0, arm_r=A((0.10, 0.54, 0.02), pole=(0.8, -0.2, -1.0), roll=-85, frame='reach'), arm_l=A((-0.18, 0.40, -0.06), pole=(-0.8, -0.3, -1.0), roll=60),
          chest=S(lean=6)),
        K(10, 'inout', arm_r=A((0.10, 0.53, 0.04), frame='reach'), chest=S(lean=7)),
        K(20, 'inout', arm_r=A((0.10, 0.54, 0.02), frame='reach'), chest=S(lean=6)),
    ]),
    'slash_wide': dict(layer='upper', length=12, phases={'antic': 4, 'contact': 5, 'recovery_end': 12}, keys=[
        K(0),
        K(4, 'out', arm_r=A((-0.30, 0.20, 0.10), pole=(0.3, -0.6, -1.0), roll=-40), chest=S(yaw=-24, lean=2)),
        K(5, 'snap', arm_r=A((0.45, 0.42, -0.02), pole=(0.6, -0.2, -1.0), roll=-80, frame='reach'), chest=S(yaw=22, lean=6)),
        K(7, 'back', chest=S(yaw=18, lean=5)),
        K(12, 'inout', **REST),
    ]),
    # ------------------------------------------------------------------ earth (and walls): palms to the ground
    'ground_slam': dict(layer='full', length=20, lock=14, phases={'antic': 6, 'contact': 9, 'recovery_end': 20}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(6, 'out', arm_r=A((0.20, 0.30, 0.20), pole=(0.6, -0.4, -1.0), roll=-40), arm_l=A((-0.20, 0.30, 0.20), pole=(-0.6, -0.4, -1.0), roll=40),
          chest=S(lean=-4), root=R(off=(0, 0, 0.02))),
        K(9, 'snap', arm_r=A((0.18, 0.42, -0.62), pole=(0.6, 0.2, -1.0), roll=-80, frame='body'), arm_l=A((-0.18, 0.42, -0.62), pole=(-0.6, 0.2, -1.0), roll=80, frame='body'),
          chest=S(lean=38), torso=S(lean=18), head=S(lean=-20), root=R(off=(0, 0, -0.32)),
          leg_r=L((0.20, -0.22, 0)), leg_l=L((-0.20, 0.20, 0))),
        K(14, 'inout', chest=S(lean=34), torso=S(lean=16), root=R(off=(0, 0, -0.30))),
        K(20, 'inout', **REST_FULL),
    ]),
    'burrow': dict(layer='full', length=16, lock=16, phases={'antic': 4, 'contact': 10, 'recovery_end': 16}, keys=[
        K(0),
        K(4, 'out', chest=S(lean=18), root=R(off=(0, 0, -0.18)), leg_r=L((0.18, -0.08, 0)), leg_l=L((-0.18, 0.08, 0)),
          arm_r=A((0.30, 0.22, -0.40), frame='body'), arm_l=A((-0.30, 0.22, -0.40), frame='body')),
        K(10, 'in', chest=S(lean=26), root=R(off=(0, 0, -0.55))),
        K(16, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ two-hand thrust after a sign (dragons)
    'dragon_release': dict(layer='full', length=20, lock=12, phases={'antic': 6, 'contact': 8, 'recovery_end': 20}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(6, 'out', arm_r=A((0.08, 0.26, 0.10), pole=(0.9, -0.3, -1.0), roll=-60), arm_l=A((-0.08, 0.26, 0.10), pole=(-0.9, -0.3, -1.0), roll=60),
          chest=S(lean=-8, yaw=-10), root=R(off=(0, 0, -0.03)), leg_r=L((0.17, -0.14, 0)), leg_l=L((-0.15, 0.14, 0))),
        K(8, 'snap', arm_r=A((0.08, 0.57, 0.12), pole=(0.8, -0.3, -1.0), roll=-80, frame='reach'),
          arm_l=A((-0.08, 0.57, 0.12), pole=(-0.8, -0.3, -1.0), roll=80, frame='reach'), chest=S(lean=10, yaw=6), head=S(lean=-6),
          root=R(off=(0, 0, -0.07))),
        K(12, 'back', chest=S(lean=8, yaw=4)),
        K(20, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ Rasengan: orb in the palm, then drive it in
    'orb_hold': dict(layer='upper', length=20, loop=True, phases={'loop': 20}, keys=[
        K(0, arm_r=A((0.16, 0.42, -0.10), pole=(0.6, -0.6, -1.0), roll=-170), arm_l=A((0.02, 0.40, 0.02), pole=(-0.8, -0.2, -1.0), roll=10),
          chest=S(yaw=14, lean=8), torso=S(yaw=6), head=S(yaw=-10, lean=6)),
        K(10, 'inout', arm_r=A((0.16, 0.43, -0.08), roll=-170), arm_l=A((0.03, 0.41, 0.05), roll=10), chest=S(yaw=15, lean=9)),
        K(20, 'inout', arm_r=A((0.16, 0.42, -0.10), roll=-170), arm_l=A((0.02, 0.40, 0.02), roll=10), chest=S(yaw=14, lean=8)),
    ]),
    'orb_thrust': dict(layer='full', length=16, lock=10, phases={'antic': 3, 'contact': 5, 'recovery_end': 16}, keys=[
        K(0, arm_r=A((0.16, 0.42, -0.10), pole=(0.6, -0.6, -1.0), roll=-170), arm_l=A((0.02, 0.40, 0.02), pole=(-0.8, -0.2, -1.0), roll=10),
          chest=S(yaw=14, lean=8)),
        K(3, 'out', arm_r=A((0.30, 0.10, -0.08), pole=(0.4, -1.0, -0.4), roll=-120), chest=S(yaw=30, lean=4),
          root=R(off=(0, 0, -0.05)), leg_r=L((0.16, -0.20, 0)), leg_l=L((-0.14, 0.22, 0))),
        K(5, 'snap', arm_r=A((0.02, 0.60, 0.0), pole=(0.7, -0.3, -1.0), roll=-90, stretch=1.1, frame='reach'),
          arm_l=A((-0.40, -0.12, -0.15), pole=POLE_L, roll=0), chest=S(yaw=-18, lean=16), torso=S(yaw=-8, lean=6), head=S(yaw=10, lean=-8),
          root=R(off=(0, 0, -0.10)), leg_r=L((0.16, -0.30, 0)), leg_l=L((-0.14, 0.34, 0))),
        K(9, 'back', arm_r=A((0.02, 0.58, 0.0), stretch=1.0, frame='reach'), chest=S(yaw=-14, lean=12)),
        K(16, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ Chidori: crackling hand held low, then the lunge
    'chidori_hold': dict(layer='upper', length=20, loop=True, phases={'loop': 20}, keys=[
        K(0, arm_r=A((0.34, 0.12, -0.36), pole=(0.6, -1.0, -0.2), roll=-30), arm_l=A((0.22, 0.10, -0.30), pole=(-0.6, -0.4, -1.0), roll=40),
          chest=S(yaw=26, lean=12), torso=S(yaw=10, lean=6), head=S(yaw=-26, lean=-4)),
        K(10, 'inout', arm_r=A((0.35, 0.13, -0.37)), chest=S(yaw=27, lean=13), shake={'amp': 0.6}),
        K(20, 'inout', arm_r=A((0.34, 0.12, -0.36)), chest=S(yaw=26, lean=12), shake={'amp': 0.0}),
    ]),
    'chidori_lunge': dict(layer='full', length=16, lock=10, phases={'antic': 2, 'contact': 5, 'recovery_end': 16}, keys=[
        K(0, arm_r=A((0.34, 0.12, -0.36), pole=(0.6, -1.0, -0.2), roll=-30), arm_l=A((0.22, 0.10, -0.30), pole=(-0.6, -0.4, -1.0), roll=40),
          chest=S(yaw=26, lean=12)),
        K(2, 'out', chest=S(yaw=30, lean=20), root=R(off=(0, 0, -0.10)), leg_r=L((0.16, -0.26, 0)), leg_l=L((-0.14, 0.30, 0))),
        K(5, 'snap', arm_r=A((0.0, 0.62, 0.02), pole=(0.7, -0.2, -1.0), roll=-80, stretch=1.12, frame='reach'),
          arm_l=A((-0.42, -0.25, -0.12), pole=POLE_L, roll=0), chest=S(yaw=-20, lean=20), torso=S(yaw=-8, lean=10), head=S(yaw=12, lean=-12),
          root=R(off=(0, 0, -0.14)), leg_r=L((0.16, -0.36, 0)), leg_l=L((-0.14, 0.40, 0))),
        K(9, 'back', arm_r=A((0.0, 0.60, 0.02), stretch=1.0, frame='reach')),
        K(16, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ throw (Rasenshuriken, thrown tools)
    'throw_overhand': dict(layer='full', length=16, lock=10, phases={'antic': 5, 'contact': 7, 'recovery_end': 16}, keys=[
        K(0, arm_r=A((0.30, 0.10, 0.45), pole=(0.4, -1.0, 0.4), roll=-150), chest=S(yaw=18, lean=-4)),
        K(5, 'out', arm_r=A((0.36, -0.20, 0.52), pole=(0.4, -1.0, 0.6), roll=-160), arm_l=A((-0.30, 0.40, 0.10), pole=(-0.8, -0.2, -1.0), roll=20),
          chest=S(yaw=34, lean=-10), torso=S(yaw=12), root=R(off=(0, 0, -0.03)), leg_r=L((0.18, -0.20, 0)), leg_l=L((-0.14, 0.22, 0))),
        K(7, 'snap', arm_r=A((0.10, 0.58, 0.10), pole=(0.6, -0.3, -1.0), roll=-90, stretch=1.08, frame='reach'),
          arm_l=A((-0.40, -0.12, -0.20), pole=POLE_L, roll=0), chest=S(yaw=-20, lean=14), torso=S(yaw=-8, lean=6), head=S(yaw=8, lean=-6),
          root=R(off=(0, 0, -0.08))),
        K(10, 'back', chest=S(yaw=-16, lean=12)),
        K(16, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ Kirin: hand raised to the storm, then brought down
    'sky_call': dict(layer='full', length=30, lock=24, phases={'antic': 10, 'contact': 18, 'recovery_end': 30}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(10, 'out', arm_r=A((0.30, 0.06, 0.80), pole=(0.8, -0.6, 0.4), roll=-120, stretch=1.05), arm_l=A((-0.40, -0.05, -0.28), pole=POLE_L, roll=0),
          chest=S(lean=-14, side=-6), head=S(lean=-30), root=R(off=(0, 0, 0.0))),
        K(16, 'inout', arm_r=A((0.30, 0.10, 0.82), stretch=1.06), head=S(lean=-32)),
        K(18, 'snap', arm_r=A((0.30, 0.55, -0.10), pole=(0.8, -0.2, -1.0), roll=-80, frame='reach'), chest=S(lean=18, side=2), head=S(lean=-6),
          root=R(off=(0, 0, -0.10)), leg_r=L((0.18, -0.20, 0)), leg_l=L((-0.16, 0.20, 0))),
        K(24, 'inout', chest=S(lean=14)),
        K(30, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ point (hound, beams), flex (armors), pulse
    'point_forward': dict(layer='upper', length=12, phases={'antic': 3, 'contact': 4, 'recovery_end': 12}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(3, 'out', arm_r=A((0.30, 0.10, 0.10), pole=(0.6, -0.6, -1.0), roll=-40), chest=S(yaw=16)),
        K(4, 'snap', arm_r=A((-0.04, 0.58, 0.02), pole=(0.6, -0.2, -1.0), roll=-80, frame='reach'), arm_l=A(REST_L, pole=POLE_L, roll=0),
          chest=S(yaw=-10, lean=5)),
        K(6, 'back', arm_r=A((-0.04, 0.57, 0.01), frame='reach')),
        K(12, 'inout', **REST),
    ]),
    'power_flex': dict(layer='full', length=20, lock=12, phases={'antic': 6, 'contact': 9, 'recovery_end': 20}, keys=[
        K(0),
        K(6, 'out', arm_r=A((0.12, 0.20, -0.10), pole=(0.8, -0.5, -1.0), roll=-40), arm_l=A((-0.12, 0.20, -0.10), pole=(-0.8, -0.5, -1.0), roll=40),
          chest=S(lean=20), head=S(lean=10), root=R(off=(0, 0, -0.12)), leg_r=L((0.24, 0, 0)), leg_l=L((-0.24, 0, 0))),
        K(9, 'snap', arm_r=A((0.55, 0.05, -0.15), pole=(0.6, -0.6, -1.0), roll=-20), arm_l=A((-0.55, 0.05, -0.15), pole=(-0.6, -0.6, -1.0), roll=20),
          chest=S(lean=-12), head=S(lean=-14), root=R(off=(0, 0, -0.04)), shake={'amp': 0.8}),
        K(14, 'inout', chest=S(lean=-8), shake={'amp': 0.0}),
        K(20, 'inout', **REST_FULL),
    ]),
    'pulse_crouch': dict(layer='full', length=16, lock=10, phases={'antic': 4, 'contact': 6, 'recovery_end': 16}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(4, 'out', chest=S(lean=26), root=R(off=(0, 0, -0.20)), leg_r=L((0.22, -0.05, 0)), leg_l=L((-0.22, 0.05, 0)),
          arm_r=A((0.14, 0.26, -0.06), pole=(0.8, -0.4, -1.0), roll=-50), arm_l=A((-0.14, 0.26, -0.06), pole=(-0.8, -0.4, -1.0), roll=50)),
        K(6, 'snap', chest=S(lean=-10), root=R(off=(0, 0, -0.02)), arm_r=A((0.62, 0.0, -0.10), pole=(0.6, -0.6, -1.0), roll=-20),
          arm_l=A((-0.62, 0.0, -0.10), pole=(-0.6, -0.6, -1.0), roll=20), head=S(lean=-10)),
        K(10, 'back', chest=S(lean=-6)),
        K(16, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ Academy: puff (clone, transformation)
    'seal_release': dict(layer='upper', length=12, phases={'antic': 3, 'contact': 4, 'recovery_end': 12}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L, chest=S(lean=4)),
        K(3, 'out', arm_r=A((0.04, 0.34, 0.10), pole=(0.9, -0.3, -1.0), roll=-65), arm_l=A((-0.04, 0.34, 0.10), pole=(-0.9, -0.3, -1.0), roll=65), chest=S(lean=8)),
        K(4, 'snap', chest=S(lean=0), arm_r=A((0.30, 0.15, -0.10), pole=(0.6, -0.8, -1.0), roll=-20), arm_l=A((-0.30, 0.15, -0.10), pole=(-0.6, -0.8, -1.0), roll=20)),
        K(12, 'inout', **REST),
    ]),
    # ------------------------------------------------------------------ Strong Fist taijutsu
    'spin_kick': dict(layer='full', length=14, lock=10, phases={'antic': 3, 'contact': 6, 'recovery_end': 14}, keys=[
        K(0),
        K(3, 'out', root=R(off=(0, 0, -0.12)), chest=S(yaw=-30, lean=10), leg_r=L((0.20, -0.10, 0)), leg_l=L((-0.18, 0.10, 0)),
          arm_r=A((0.42, 0.10, -0.05), pole=POLE_R, roll=-20), arm_l=A((-0.30, 0.25, 0.0), pole=POLE_L, roll=20)),
        K(6, 'snap', root=R(off=(0, 0, -0.04), yaw=180), chest=S(yaw=20, lean=-4, side=-10), leg_r=L((0.85, 0.25, 0.55)),
          leg_l=L((-0.10, 0.0, 0)), arm_r=A((0.30, -0.30, 0.10), pole=POLE_R), arm_l=A((-0.55, 0.05, 0.05), pole=POLE_L)),
        K(9, 'inout', root=R(off=(0, 0, -0.04), yaw=330), leg_r=L((0.40, 0.10, 0.25))),
        K(14, 'inout', **dict(REST_FULL, root=R(off=(0, 0, 0), yaw=360))),
    ]),
    'rising_kick': dict(layer='full', length=14, lock=10, phases={'antic': 4, 'contact': 6, 'recovery_end': 14}, keys=[
        K(0),
        K(4, 'out', root=R(off=(0, 0, -0.30)), chest=S(lean=24), leg_r=L((0.16, 0.15, 0)), leg_l=L((-0.20, -0.20, 0)),
          arm_r=A((0.20, 0.10, -0.50), frame='body'), arm_l=A((-0.20, 0.10, -0.50), frame='body')),
        K(6, 'snap', root=R(off=(0, 0, -0.10)), chest=S(lean=-18), leg_r=L((0.10, 0.45, 1.05)), leg_l=L((-0.14, -0.05, 0)),
          arm_r=A((0.55, -0.10, -0.10), pole=POLE_R), arm_l=A((-0.55, -0.10, -0.10), pole=POLE_L), head=S(lean=-10)),
        K(9, 'back', leg_r=L((0.10, 0.40, 0.95))),
        K(14, 'inout', **REST_FULL),
    ]),
    'lotus_slam': dict(layer='full', length=24, lock=20, phases={'antic': 4, 'contact': 16, 'recovery_end': 24}, keys=[
        K(0),
        K(4, 'out', root=R(off=(0, 0, -0.30)), chest=S(lean=26), leg_r=L((0.16, 0.12, 0)), leg_l=L((-0.20, -0.20, 0))),
        K(6, 'snap', root=R(off=(0, 0, -0.08)), chest=S(lean=-20), leg_r=L((0.08, 0.40, 1.05)), leg_l=L((-0.14, -0.05, 0))),
        K(12, 'inout', root=R(off=(0, 0, 0.0)), chest=S(lean=30), leg_r=L((0.14, -0.05, 0.0)), leg_l=L((-0.14, -0.05, 0.0)),
          arm_r=A((0.10, 0.42, -0.05), pole=(0.8, -0.3, -1.0), roll=-60), arm_l=A((-0.10, 0.42, -0.05), pole=(-0.8, -0.3, -1.0), roll=60)),
        K(16, 'snap', root=R(off=(0, 0, -0.40)), chest=S(lean=40), torso=S(lean=16), leg_r=L((0.22, -0.20, 0)), leg_l=L((-0.22, 0.25, 0)),
          arm_r=A((0.14, 0.45, -0.55), frame='body'), arm_l=A((-0.14, 0.45, -0.55), frame='body'), shake={'amp': 1.0}),
        K(20, 'inout', chest=S(lean=30), shake={'amp': 0.0}),
        K(24, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ 1.1.6 dedicated families
    'eye_focus': dict(layer='upper', length=14, phases={'antic': 4, 'contact': 5, 'recovery_end': 14}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(4, 'out', arm_r=A((0.10, 0.22, 0.36), pole=(0.9, -0.3, -0.6), roll=-80), arm_l=A(REST_L, pole=POLE_L, roll=0),
          chest=S(lean=4), head=S(lean=8)),
        K(5, 'snap', arm_r=A((0.09, 0.24, 0.37), pole=(0.9, -0.3, -0.6), roll=-85), head=S(lean=-4), chest=S(yaw=-6, lean=2)),
        K(9, 'back', head=S(lean=-2)),
        K(14, 'inout', **REST),
    ]),
    'shadow_kneel': dict(layer='full', length=18, lock=12, phases={'antic': 5, 'contact': 7, 'recovery_end': 18}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(5, 'out', root=R(off=(0, 0, -0.35)), chest=S(lean=20), head=S(lean=-6), leg_r=L((0.20, -0.20, 0)), leg_l=L((-0.18, 0.18, 0)),
          arm_r=A((0.05, 0.32, -0.04), pole=(0.9, -0.3, -1.0), roll=-60), arm_l=A((-0.05, 0.32, -0.04), pole=(-0.9, -0.3, -1.0), roll=60)),
        K(7, 'snap', chest=S(lean=14), head=S(lean=-12), root=R(off=(0, 0, -0.38)), shake={'amp': 0.3}),
        K(12, 'inout', shake={'amp': 0.0}),
        K(18, 'inout', **REST_FULL),
    ]),
    'mind_frame': dict(layer='upper', length=14, phases={'antic': 4, 'contact': 5, 'recovery_end': 14}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(4, 'out', arm_r=A((0.07, 0.42, 0.22), pole=(0.9, -0.2, -0.6), roll=-30), arm_l=A((-0.07, 0.42, 0.22), pole=(-0.9, -0.2, -0.6), roll=30),
          head=S(lean=4), chest=S(lean=4)),
        K(5, 'snap', arm_r=A((0.06, 0.52, 0.20), pole=(0.9, -0.2, -0.6), roll=-30), arm_l=A((-0.06, 0.52, 0.20), pole=(-0.9, -0.2, -0.6), roll=30),
          chest=S(lean=8)),
        K(9, 'back', chest=S(lean=6)),
        K(14, 'inout', **REST),
    ]),
    'kneel_palm': dict(layer='full', length=20, lock=14, phases={'antic': 5, 'contact': 9, 'recovery_end': 20}, keys=[
        K(0, arm_r=SIGN_R, arm_l=SIGN_L),
        K(5, 'out', arm_r=A((0.25, 0.25, 0.28), pole=(0.6, -0.4, -1.0), roll=-40), arm_l=A((-0.20, 0.20, -0.10), pole=POLE_L, roll=20),
          root=R(off=(0, 0, -0.18)), chest=S(lean=12)),
        K(9, 'snap', arm_r=A((0.16, 0.42, -0.62), pole=(0.6, 0.2, -1.0), roll=-90, frame='body'), arm_l=A((-0.20, 0.30, -0.32), pole=POLE_L, roll=20),
          root=R(off=(0, 0, -0.45)), chest=S(lean=40), torso=S(lean=14), head=S(lean=-22),
          leg_r=L((0.18, 0.30, 0)), leg_l=L((-0.16, -0.32, 0)), shake={'amp': 0.6}),
        K(14, 'inout', chest=S(lean=36), shake={'amp': 0.0}),
        K(20, 'inout', **REST_FULL),
    ]),
    'beast_roar': dict(layer='full', length=22, lock=14, phases={'antic': 6, 'contact': 10, 'recovery_end': 22}, keys=[
        K(0),
        K(6, 'out', root=R(off=(0, 0, -0.40)), chest=S(lean=45), torso=S(lean=10), head=S(lean=-25),
          arm_r=A((0.22, 0.42, -0.62), pole=(0.6, 0.2, -1.0), roll=-60, frame='body'), arm_l=A((-0.22, 0.42, -0.62), pole=(-0.6, 0.2, -1.0), roll=60, frame='body'),
          leg_r=L((0.28, -0.10, 0)), leg_l=L((-0.28, -0.10, 0))),
        K(10, 'snap', root=R(off=(0, 0, -0.15)), chest=S(lean=-20), torso=S(lean=-4), head=S(lean=-30),
          arm_r=A((0.48, 0.10, 0.10), pole=(0.6, -0.6, -1.0), roll=-20), arm_l=A((-0.48, 0.10, 0.10), pole=(-0.6, -0.6, -1.0), roll=20), shake={'amp': 1.0}),
        K(15, 'inout', chest=S(lean=-14), shake={'amp': 0.0}),
        K(22, 'inout', **REST_FULL),
    ]),
    'gate_burst': dict(layer='full', length=20, lock=12, phases={'antic': 5, 'contact': 8, 'recovery_end': 20}, keys=[
        K(0),
        K(5, 'out', arm_r=A((-0.12, 0.22, 0.05), pole=(0.8, -0.5, -1.0), roll=-40), arm_l=A((0.12, 0.20, 0.02), pole=(-0.8, -0.5, -1.0), roll=40),
          root=R(off=(0, 0, -0.18)), chest=S(lean=18), head=S(lean=8), leg_r=L((0.26, 0, 0)), leg_l=L((-0.26, 0, 0))),
        K(8, 'snap', arm_r=A((0.42, 0.10, -0.35), pole=(0.6, -0.6, -1.0), roll=-20), arm_l=A((-0.42, 0.10, -0.35), pole=(-0.6, -0.6, -1.0), roll=20),
          root=R(off=(0, 0, -0.25)), chest=S(lean=-10), head=S(lean=-12), shake={'amp': 1.0}),
        K(13, 'inout', chest=S(lean=-6), shake={'amp': 0.0}),
        K(20, 'inout', **REST_FULL),
    ]),
    'gentle_strike': dict(layer='full', length=16, lock=10, phases={'antic': 4, 'contact': 7, 'recovery_end': 16}, keys=[
        K(0),
        K(4, 'out', root=R(off=(0, 0, -0.15)), chest=S(yaw=-20, lean=6), leg_r=L((0.20, -0.25, 0)), leg_l=L((-0.20, 0.25, 0)),
          arm_r=A((0.30, -0.15, -0.10), pole=POLE_R, roll=-20), arm_l=A((-0.05, 0.45, 0.10), pole=(-0.8, -0.2, -1.0), roll=80)),
        K(7, 'snap', chest=S(yaw=15, lean=8), arm_r=A((0.05, 0.60, 0.02), pole=(0.8, -0.2, -1.0), roll=-85, stretch=1.08, frame='reach'),
          arm_l=A((-0.30, -0.10, -0.05), pole=POLE_L, roll=20)),
        K(9, 'back', arm_r=A((0.05, 0.58, 0.02), stretch=1.0, frame='reach')),
        K(16, 'inout', **REST_FULL),
    ]),
    'clay_toss': dict(layer='full', length=16, lock=8, phases={'antic': 4, 'contact': 7, 'recovery_end': 16}, keys=[
        K(0),
        K(4, 'out', arm_r=A((0.30, 0.0, -0.30), pole=POLE_R, roll=-30), arm_l=A((0.0, 0.16, -0.22), pole=(-0.8, -0.5, -1.0), roll=40),
          chest=S(yaw=25, lean=10), root=R(off=(0, 0, -0.08))),
        K(7, 'snap', arm_r=A((0.15, 0.45, 0.35), pole=(0.8, -0.3, -1.0), roll=-60), arm_l=A((-0.15, 0.45, 0.35), pole=(-0.8, -0.3, -1.0), roll=60),
          chest=S(yaw=-5, lean=-8), head=S(lean=-8), root=R(off=(0, 0, 0))),
        K(10, 'back', chest=S(lean=-4)),
        K(16, 'inout', **REST_FULL),
    ]),
    'gust_sweep': dict(layer='full', length=16, lock=10, phases={'antic': 4, 'contact': 6, 'recovery_end': 16}, keys=[
        K(0),
        K(4, 'out', arm_r=A((-0.18, 0.28, -0.18), pole=(0.6, -0.6, -1.0), roll=-30), arm_l=A((-0.46, 0.02, -0.15), pole=POLE_L, roll=20),
          chest=S(yaw=-35, lean=8), root=R(off=(0, 0, -0.10)), leg_r=L((0.22, 0, 0)), leg_l=L((-0.22, 0, 0))),
        K(6, 'snap', arm_r=A((0.40, 0.20, 0.12), pole=(0.6, -0.6, -1.0), roll=-20), arm_l=A((0.08, 0.40, 0.10), pole=(-0.6, -0.4, -1.0), roll=40),
          chest=S(yaw=30, lean=-6)),
        K(9, 'back', chest=S(yaw=26)),
        K(16, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ 1.1.7 Strong Fist finishers
    'peacock_flurry': dict(layer='full', length=24, lock=18, phases={'antic': 4, 'contact': 8, 'recovery_end': 24}, keys=[
        K(0),
        K(4, 'out', root=R(off=(0, 0, -0.16)), chest=S(yaw=-10, lean=8), leg_r=L((0.20, -0.22, 0)), leg_l=L((-0.20, 0.24, 0)),
          arm_r=A((0.22, 0.05, -0.12), pole=POLE_R, roll=-30), arm_l=A((-0.22, 0.05, -0.12), pole=POLE_L, roll=30)),
        K(6, 'snap', arm_r=A((0.08, 0.56, 0.06), pole=(0.8, -0.2, -1.0), roll=-80, frame='reach'), arm_l=A((-0.20, 0.10, -0.10), pole=POLE_L, roll=30), chest=S(yaw=12, lean=8)),
        K(8, 'snap', arm_l=A((-0.08, 0.56, 0.10), pole=(-0.8, -0.2, -1.0), roll=80, frame='reach'), arm_r=A((0.20, 0.10, -0.10), pole=POLE_R, roll=-30), chest=S(yaw=-12, lean=8)),
        K(10, 'snap', arm_r=A((0.06, 0.56, 0.14), pole=(0.8, -0.2, -1.0), roll=-80, frame='reach'), arm_l=A((-0.20, 0.10, -0.10), pole=POLE_L, roll=30), chest=S(yaw=12, lean=8)),
        K(12, 'snap', arm_l=A((-0.06, 0.56, 0.02), pole=(-0.8, -0.2, -1.0), roll=80, frame='reach'), arm_r=A((0.20, 0.10, -0.10), pole=POLE_R, roll=-30), chest=S(yaw=-12, lean=8)),
        K(14, 'snap', arm_r=A((0.08, 0.56, 0.08), pole=(0.8, -0.2, -1.0), roll=-80, frame='reach'), arm_l=A((-0.08, 0.56, 0.08), pole=(-0.8, -0.2, -1.0), roll=80, frame='reach'),
          chest=S(yaw=0, lean=12), shake={'amp': 0.8}),
        K(18, 'inout', chest=S(lean=8), shake={'amp': 0.0}),
        K(24, 'inout', **REST_FULL),
    ]),
    'tiger_fist': dict(layer='full', length=22, lock=16, phases={'antic': 8, 'contact': 11, 'recovery_end': 22}, keys=[
        K(0),
        K(8, 'out', root=R(off=(0, 0, -0.22)), chest=S(yaw=-30, lean=14), head=S(lean=-6), leg_r=L((0.22, -0.30, 0)), leg_l=L((-0.22, 0.28, 0)),
          arm_r=A((0.30, -0.10, -0.05), pole=POLE_R, roll=-40), arm_l=A((0.10, -0.05, -0.05), pole=(-0.8, -0.5, -1.0), roll=40)),
        K(11, 'snap', root=R(off=(0, 0, -0.14)), chest=S(yaw=4, lean=10), head=S(lean=-4),
          arm_r=A((0.04, 0.60, 0.04), pole=(0.8, -0.2, -1.0), roll=-85, stretch=1.08, frame='reach'),
          arm_l=A((-0.04, 0.58, 0.04), pole=(-0.8, -0.2, -1.0), roll=85, stretch=1.08, frame='reach'), shake={'amp': 1.0}),
        K(15, 'back', arm_r=A((0.04, 0.58, 0.04), stretch=1.0, frame='reach'), arm_l=A((-0.04, 0.56, 0.04), stretch=1.0, frame='reach'), shake={'amp': 0.0}),
        K(22, 'inout', **REST_FULL),
    ]),
    # ------------------------------------------------------------------ Naruto run (GDD: sprint after 2 seconds)
    'ninja_run': dict(layer='upper', length=10, loop=True, phases={'loop': 10}, transition=0.12, keys=[
        K(0, arm_r=A((0.26, -0.40, -0.16), pole=(0.6, -0.2, 1.0), roll=10), arm_l=A((-0.26, -0.40, -0.16), pole=(-0.6, -0.2, 1.0), roll=-10),
          chest=S(lean=28), head=S(lean=-24)),
        K(5, 'inout', arm_r=A((0.26, -0.42, -0.12), pole=(0.6, -0.2, 1.0), roll=10), arm_l=A((-0.26, -0.42, -0.12), pole=(-0.6, -0.2, 1.0), roll=-10),
          chest=S(lean=30), head=S(lean=-26)),
        K(10, 'inout', arm_r=A((0.26, -0.40, -0.16), pole=(0.6, -0.2, 1.0), roll=10), arm_l=A((-0.26, -0.40, -0.16), pole=(-0.6, -0.2, 1.0), roll=-10),
          chest=S(lean=28), head=S(lean=-24)),
    ]),
}
