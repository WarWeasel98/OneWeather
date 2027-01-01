package dev.oneweather.trial;
final class Preset {
 static int level(int mode) {
  switch(mode) {
   case 4: case 5: case 15: return 2; // Storm, Tornado, Blizzard
   default: return 1;
  }
 }
}
