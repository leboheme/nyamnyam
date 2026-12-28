<?xml version='1.0' encoding='utf-8'?>
<tileset version="1.10" tiledversion="1.12.0" name="room-objects" tilewidth="128" tileheight="128" tilecount="35" columns="8" objectalignment="bottomleft">
 <grid orientation="orthogonal" width="32" height="32" />
 <tile id="0" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="1" />
   <property name="faces" value="top" />
  </properties>
  <image source="collision/1.png" width="32" height="32" />
 </tile>
 <tile id="1" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="2" />
   <property name="faces" value="left" />
  </properties>
  <image source="collision/2.png" width="32" height="32" />
 </tile>
 <tile id="2" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="3" />
   <property name="faces" value="top,left" />
  </properties>
  <image source="collision/3.png" width="32" height="32" />
 </tile>
 <tile id="3" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="4" />
   <property name="faces" value="right" />
  </properties>
  <image source="collision/4.png" width="32" height="32" />
 </tile>
 <tile id="4" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="5" />
   <property name="faces" value="top,right" />
  </properties>
  <image source="collision/5.png" width="32" height="32" />
 </tile>
 <tile id="5" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="6" />
   <property name="faces" value="right,left" />
  </properties>
  <image source="collision/6.png" width="32" height="32" />
 </tile>
 <tile id="6" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="7" />
   <property name="faces" value="top,right,left" />
  </properties>
  <image source="collision/7.png" width="32" height="32" />
 </tile>
 <tile id="7" type="collision">
  <properties>
   <property name="collisionMask" value="15" type="int" />
   <property name="faces" value="solid" />
  </properties>
  <image source="collision/solid.png" width="32" height="32" />
 </tile>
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
 <tile id="16">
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
 <tile id="24" type="breakable_block">
  <properties>
   <property name="kind" value="breakable_block" />
  </properties>
  <image source="breakable_block.png" width="32" height="32" />
 </tile>
 <tile id="21" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="17" />
   <property name="faces" value="top" />
  </properties>
  <image source="collision/soft_top.png" width="32" height="32" />
 </tile>
 <tile id="22" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="18" />
   <property name="faces" value="left" />
  </properties>
  <image source="collision/soft_left.png" width="32" height="32" />
 </tile>
 <tile id="23" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="19" />
   <property name="faces" value="top,left" />
  </properties>
  <image source="collision/soft_top_left.png" width="32" height="32" />
 </tile>
 <tile id="25" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="20" />
   <property name="faces" value="right" />
  </properties>
  <image source="collision/soft_right.png" width="32" height="32" />
 </tile>
 <tile id="26" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="21" />
   <property name="faces" value="top,right" />
  </properties>
  <image source="collision/soft_top_right.png" width="32" height="32" />
 </tile>
 <tile id="27" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="22" />
   <property name="faces" value="right,left" />
  </properties>
  <image source="collision/soft_right_left.png" width="32" height="32" />
 </tile>
 <tile id="28" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="23" />
   <property name="faces" value="top,right,left" />
  </properties>
  <image source="collision/soft_top_right_left.png" width="32" height="32" />
 </tile>
 <tile id="29" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="31" />
   <property name="faces" value="solid" />
  </properties>
  <image source="collision/soft_solid.png" width="32" height="32" />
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
