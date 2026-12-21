<?xml version='1.0' encoding='utf-8'?>
<tileset version="1.10" tiledversion="1.12.0" name="room-tools" tilewidth="64" tileheight="64" tilecount="9" columns="0" objectalignment="bottomleft">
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
 <tile id="7">
  <properties>
   <property name="kind" value="bubbleAttractor" />
  </properties>
  <image source="objects.svg" width="64" height="64" />
 </tile>
 <tile id="8" type="breakable_block">
  <properties>
   <property name="kind" value="breakable_block" />
  </properties>
  <image source="breakable_block.png" width="32" height="32" />
 </tile>
</tileset>
