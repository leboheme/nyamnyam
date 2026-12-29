<?xml version='1.0' encoding='utf-8'?>
<tileset version="1.10" tiledversion="1.12.0" name="room-objects" tilewidth="128" tileheight="128" tilecount="18" columns="8" objectalignment="bottomleft">
 <grid orientation="orthogonal" width="32" height="32" />
 <tile id="8" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="N0" />
  </properties>
  <image source="doors/n0.svg" width="64" height="64" />
 </tile>
 <tile id="9" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="N1" />
  </properties>
  <image source="doors/n1.svg" width="64" height="64" />
 </tile>
 <tile id="10" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="S0" />
  </properties>
  <image source="doors/s0.svg" width="64" height="64" />
 </tile>
 <tile id="11" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="S1" />
  </properties>
  <image source="doors/s1.svg" width="64" height="64" />
 </tile>
 <tile id="12" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="W0" />
  </properties>
  <image source="doors/w0.svg" width="32" height="128" />
 </tile>
 <tile id="13" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="W1" />
  </properties>
  <image source="doors/w1.svg" width="32" height="128" />
 </tile>
 <tile id="14" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="E0" />
  </properties>
  <image source="doors/e0.svg" width="32" height="128" />
 </tile>
 <tile id="15" type="door">
  <properties>
   <property name="kind" value="door" />
   <property name="slot" value="E1" />
  </properties>
  <image source="doors/e1.svg" width="32" height="128" />
 </tile>
 <tile id="16" type="attractor">
  <properties>
   <property name="kind" value="bubbleAttractor" />
  </properties>
  <image source="objects.svg" width="64" height="64" />
 </tile>
 <tile id="17" type="bubbleEmitter">
  <properties>
   <property name="kind" value="bubbleEmitter" />
   <property name="direction" value="NORTH" />
   <property name="bubbleType" value="EMPTY" />
  </properties>
  <image source="bubbles/emitter_n.svg" width="64" height="32" />
 </tile>
 <tile id="18" type="bubbleEmitter">
  <properties>
   <property name="kind" value="bubbleEmitter" />
   <property name="direction" value="SOUTH" />
   <property name="bubbleType" value="EMPTY" />
  </properties>
  <image source="bubbles/emitter_s.svg" width="64" height="32" />
 </tile>
 <tile id="19" type="bubbleEmitter">
  <properties>
   <property name="kind" value="bubbleEmitter" />
   <property name="direction" value="WEST" />
   <property name="bubbleType" value="EMPTY" />
  </properties>
  <image source="bubbles/emitter_w.svg" width="32" height="64" />
 </tile>
 <tile id="20" type="bubbleEmitter">
  <properties>
   <property name="kind" value="bubbleEmitter" />
   <property name="direction" value="EAST" />
   <property name="bubbleType" value="EMPTY" />
  </properties>
  <image source="bubbles/emitter_e.svg" width="32" height="64" />
 </tile>
 <tile id="30" type="fire">
  <properties>
   <property name="kind" value="fire" />
   <property name="initialState" value="LIT" />
  </properties>
  <image source="fire.png" width="32" height="32" />
 </tile>
 <tile id="31" type="fire">
  <properties>
   <property name="kind" value="fire" />
   <property name="initialState" value="EXTINGUISHED" />
  </properties>
  <image source="fire_off.png" width="32" height="32" />
 </tile>
 <tile id="32" type="glass">
  <properties>
   <property name="kind" value="glass" />
  </properties>
  <image source="glass.png" width="32" height="32" />
 </tile>
 <tile id="33" type="electric_panel">
  <properties>
   <property name="kind" value="electric_panel" />
   <property name="pattern" value="TWO_SAFE" />
  </properties>
  <image source="electric_panel.png" width="32" height="32" />
 </tile>
 <tile id="34" type="portal">
  <properties>
   <property name="kind" value="portal" />
  </properties>
  <image source="portals/e0.svg" width="64" height="64" />
 </tile>
</tileset>
