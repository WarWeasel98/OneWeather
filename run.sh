#!/bin/bash
set -eu
cd "$(dirname "$0")"
for f in test_snow.py test_card.py test_effects.py test_storm.py check.py test_engine.py test_phase2.py test_home.py test_travel.py test_atmos.py test_clouds.py test_twister.py test_water.py;do python3 "$f";done
bash validate.sh
