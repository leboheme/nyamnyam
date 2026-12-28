<?xml version="1.0" encoding="UTF-8"?>
<tileset version="1.10" tiledversion="1.12.0" name="room-tiles" tilewidth="32" tileheight="32" tilecount="3" columns="3">
 <grid orientation="orthogonal" width="32" height="32" />
 <tile id="0" type="SOLID"><properties><property name="collisionMask" type="int" value="15" /></properties><image source="collision/solid.png" width="32" height="32" /></tile>
 <tile id="1" type="TOP"><properties><property name="collisionMask" type="int" value="1" /></properties><image source="collision/1.png" width="32" height="32" /></tile>
 <tile id="2" type="BROKEN"><properties><property name="roomTile" value="BROKEN" /></properties><image source="breakable_block.png" width="32" height="32" /></tile>
</tileset>
