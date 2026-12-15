<?xml version='1.0' encoding='UTF-8'?>
<tileset version="1.10" tiledversion="1.12.0" name="collision-32" tilewidth="32" tileheight="32" tilecount="7" columns="4">
 <image source="collision-32.png" width="128" height="64" />
 <tile id="0" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="1" />
   <property name="faces" value="top" />
  </properties>
 </tile>
 <tile id="1" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="2" />
   <property name="faces" value="left" />
  </properties>
 </tile>
 <tile id="2" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="3" />
   <property name="faces" value="top,left" />
  </properties>
 </tile>
 <tile id="3" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="4" />
   <property name="faces" value="right" />
  </properties>
 </tile>
 <tile id="4" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="5" />
   <property name="faces" value="top,right" />
  </properties>
 </tile>
 <tile id="5" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="6" />
   <property name="faces" value="right,left" />
  </properties>
 </tile>
 <tile id="6" type="collision">
  <properties>
   <property name="collisionMask" type="int" value="7" />
   <property name="faces" value="top,right,left" />
  </properties>
 </tile>
</tileset>