package com.stringclient.home.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.CompletableFuture;

/** Lets the account switcher change who the game is signed in as. */
@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Mutable @Accessor("user") void stringclient$setUser(User user);
	@Mutable @Accessor("userApiService") void stringclient$setUserApiService(UserApiService service);
	@Mutable @Accessor("profileKeyPairManager") void stringclient$setKeys(ProfileKeyPairManager keys);
	@Mutable @Accessor("profileFuture") void stringclient$setProfile(CompletableFuture<ProfileResult> profile);
}
