package dev.whiteout.power;

import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.Registries;

// Only the surveyed barrels on the winter-pass map. No inventory scanning or chunk tickets.
record SupplyCache(BlockPos note, BlockPos barrel, boolean boiler, Item item, String hint){
 static SupplyCache at(int n){
  if(n<2||n>10)return null;
  int x=8320+(n-1)%3*384,z=8320+(n-1)/3*384;
  boolean west=n==2||n==4||n==6||n==9||n==10;
  var target=west?new BlockPos(x-(n==2?15:57),73,z-9):new BlockPos(x+62,72,z+92);
  var origin=switch(n){
   case 4,7->new BlockPos(x-12,73,z-1);
   case 3->new BlockPos(x-3,71,z-92);
   case 5,8->new BlockPos(x-3,71,z-90);
   case 6->new BlockPos(x-3,71,z-92);
   default->new BlockPos(x-3,71,z-84);
  };
  return switch(n){
   case 2->new SupplyCache(origin,target,west,Items.BAKED_POTATO,"Ужин остался у котла. Ищи бочку с углём слева от дороги.");
   case 3->new SupplyCache(origin,target,west,PowerDevices.FUSE,"Запасной предохранитель спрятал у цеха. Бочка у восточной стены.");
   case 4->new SupplyCache(origin,target,west,Items.DRIED_KELP,"Сухой паёк в котельной к западу отсюда. Под крышкой угольной бочки.");
   case 5->new SupplyCache(origin,target,west,Items.BREAD,"Если пропустишь пост, иди к цеху на юго-востоке. Хлеб в бочке у стены.");
   case 6->new SupplyCache(origin,target,west,PowerDevices.FUEL,"Канистру отнёс в котельную слева от дороги. Смотри среди угля.");
   case 7->new SupplyCache(origin,target,west,PowerDevices.FUSE,"Последний целый предохранитель в бочке у цеха. Отсюда на юго-восток.");
   case 8->new SupplyCache(origin,target,west,Items.COOKED_COD,"Рыбу оставил в бочке возле цеха на юго-востоке. Заберёшь, если будет время.");
   case 9->new SupplyCache(origin,target,west,Items.BREAD,"Буханка на обратную дорогу. Котельная слева, бочка с углём.");
   default->new SupplyCache(origin,target,west,Items.BAKED_POTATO,"В угольной бочке ещё одна картошка. Котельная слева от дороги.");
  };
 }
 BarrelBlockEntity container(ServerWorld world){
  String id=Registries.BLOCK.getId(world.getBlockState(barrel).getBlock()).toString();
  if(!id.equals(boiler?"chipped:coal_barrel":"minecraft:barrel"))return null;
  return world.getBlockEntity(barrel) instanceof BarrelBlockEntity b?b:null;
 }
}
