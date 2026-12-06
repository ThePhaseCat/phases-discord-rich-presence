package com.phasesdiscord;

import com.jagrosh.discordipc.entities.RichPresence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import phasesdiscordConfigStuff.PhaseDiscordConfig;

import java.util.Arrays;

import static com.phasesdiscord.PhaseDiscordClient.LOGGER;
import static com.phasesdiscord.RPC.usingDefaultAppID;

public class Helper {
    //the entire point of this class is to shove helper functions away from the main file

    static String[] imageKeyArray = {
            "overworld", "mountain", "swamp", "blankplains", "caveoverlookview", "mountainview",
            "polar_bear", "savanna", "savanna_plateau",
            "pale_garden1", "pale_garden2", "pale_garden3", "shaders1", "shaders2", "trial_chamber",
            "spring1", "spring2", "vibrant_visuals1", "vibrant_visuals2",
            "lush_cave", "dripstone_cave", "deep_dark1", "deep_dark2", "happy_ghast1",
            "coppergolem1", "coppergolem2", "coppergolem3", "coppergolem4",
            "nautilus1", "nautilus2", "nautilus3", "spear1",
            "baby_overworld1", "baby_overworld2", "baby_overworld3", "baby_nether1", "baby_nether2", "baby_fish",
            "sulfur_cube1", "sulfur_cube2", "sulfur_cave1", "sulfur_cave2", "sulfur_cave3",
            "dappled1", "dappled2", "dappled3", "dappled4", "dappled5", "cushion1", "cushion2",
            "icecave1", "icecave2", "icecave3", "icecave4", "frostbite1", "frostbite2", "frostbite3",
            "nether", "nether2", "nether3", "nethercool",
            "the_end", "end2", "end3", "actualendbg",
            "void", "base", "base_old", "creeper_icon", "fallback", "pack",
            "chaoscubed", "deepfreeze", "tinytakeover", "wildernessbound"
    };

    //updates player head, adopted from the Fabric-DiscordRPC repo (https://github.com/larroxtv/Fabric-DiscordRPC)
    public static void updatePlayerHead(RichPresence.Builder builder, Minecraft client)
    {
        String uuid = client.getGameProfile().id().toString();
        String playerHeadImage = getPlayerHeadURL(uuid, "head", 3);
        builder.setSmallImage(playerHeadImage, client.getUser().getName());
    }

    //fetches the image URL for the player head
    private static @NotNull String getPlayerHeadURL(String uuid, String type, int size)
    {
        return PhaseDiscordConfig.playerHeadServiceURL.replace("%uuid", uuid);
    }

    //returns the string/name of the item the player is currently holding
    public static String getHeldItem(boolean isAdvancedMode, Minecraft client)
    {
        String finalResult = ""; //default value
        String item_name = ""; //default value
        if(client.player != null)
        {
            ItemStack held_item = client.player.getItemInHand(InteractionHand.MAIN_HAND);
            item_name = held_item.getHoverName().getString();
            if(isAdvancedMode)
            {
                if(!held_item.isEmpty())
                {
                    finalResult = PhaseDiscordConfig.mainAdvancedModeDetailWhenHoldingItem.replace("%s", item_name);
                    finalResult = finalResult.replace("%item", item_name);
                }
                else
                {
                    finalResult = PhaseDiscordConfig.mainAdvancedModeDetail;
                }

                return finalResult;
            }
            else //simple mode
            {
                if(!PhaseDiscordConfig.enableItem)
                {
                    finalResult = Component.translatable("phases-discord-rich-presence.midnightconfig.mainAdvancedModeDetailTextField").getString();
                }
                else
                {
                    if(!held_item.isEmpty())
                    {
                        finalResult = Component.translatable("phases-discord-rich-presence.midnightconfig.mainAdvancedModeDetailWhenHoldingItemTextField").getString().replace("%item", item_name);
                    }
                    else
                    {
                        finalResult = Component.translatable("phases-discord-rich-presence.midnightconfig.mainAdvancedModeDetailTextField").getString();
                    }
                }

                return finalResult;
            }
        }

        return "(If this is showing, then a bug has occured)"; //just in case, but this should never be shown
    }

    //helper function to get the advanced mode image key based on passed in values
    public static String getAdvancedModeImageKey(boolean inMultiplayer, String multiplayerKey, String singleplayerKey, String serverIP)
    {
        if(inMultiplayer)
        {
            if(!checkIfImageKeyIsValid(multiplayerKey, true))
            {
                return "fallback";
            }
            else if(multiplayerKey.equals("server"))
            {
                return "https://api.mcsrvstat.us/icon/" + serverIP;
            }
            else
            {
                return multiplayerKey;
            }
        }
        else //so singleplayer
        {
            if(!checkIfImageKeyIsValid(singleplayerKey, false))
            {
                return "fallback";
            }
            else
            {
                return singleplayerKey;
            }
        }
    }

    //updates the small image of advanced mode
    public static void updateSmallImageAdvancedMode(String name, RichPresence.Builder builder, boolean inMultiplayer, String serverIP)
    {
        if(!checkIfImageKeyIsValid(name, inMultiplayer))
        {
            builder.setSmallImage("fallback");
        }
        else
        {
            if(name.equals("server") && inMultiplayer)
            {
                String imageLink = "https://api.mcsrvstat.us/icon/"+serverIP;
                builder.setSmallImage(imageLink);
            }
            else
            {
                builder.setSmallImage(name);
            }
        }
    }

    //checks if the image string passed in through advanced mode is a valid string
    //given the array holding all possible images
    public static boolean checkIfImageKeyIsValid(String imageKey, boolean inMultiplayer)
    {
        if(Arrays.stream(imageKeyArray).anyMatch(imageKey::equals))
        {
            return true;
        }
        else
        {
            if(!usingDefaultAppID)
            {
                return true; //always return true, expect the user to have handled valid keys themselves
            }
            else if(imageKey.equals("server") && inMultiplayer) //show the server icon, so force to be true
            {
                return true;
            }
            else
            {
                //LOGGER.info(imageKey + ", " + inMultiplayer);
                LOGGER.info("An image key for advanced mode is invalid, setting to fallback.");
                LOGGER.info("Invalid Image Key was..." + imageKey);
                return false;
            }
        }
    }

    //helper method to get the right translation key for multiplayer simple state
    public static String getSimpleMultiplayerKey(boolean gamePaused)
    {
        String base = "phases-discord-rich-presence.multiplayer.";

        if(PhaseDiscordConfig.enableServerName && PhaseDiscordConfig.enableServerPlayerCount)
        {
            if(gamePaused)
            {
                return base + "full.paused";
            }
            else
            {
                return base + "full";
            }
        }

        if(PhaseDiscordConfig.enableServerName)
        {
            if(gamePaused)
            {
                return base + "serverOnly.paused";
            }
            else
            {
                return base + "serverOnly";
            }
        }

        if(PhaseDiscordConfig.enableServerPlayerCount)
        {
            if(gamePaused)
            {
                return base + "playerCountOnly.paused";
            }
            else
            {
                return base + "playerCountOnly";
            }
        }

        if(gamePaused)
        {
            return base + "base.paused";
        }
        else
        {
            return base + "base";
        }
    }

    //helper method to get right arguments to pass in for multiplayer simple state
    public static Object[] getSimpleMultiplayerArgs(ServerData server, int playerCount)
    {
        String playerCountString = getPlayerCountStringPart(playerCount);

        if(PhaseDiscordConfig.enableServerName && PhaseDiscordConfig.enableServerPlayerCount)
        {
            return new Object[]{server.name, playerCountString};
        }

        if(PhaseDiscordConfig.enableServerName)
        {
            return new Object[]{server.name};
        }

        if(PhaseDiscordConfig.enableServerPlayerCount)
        {
            return new Object[]{playerCountString};
        }

        return new Object[]{}; //just in case
    }

    public static String getPlayerCountStringPart(int playerCount)
    {
        if(playerCount == 1) //playing by yourself
        {
            return Component.translatable("phases-discord-rich-presence.multiplayer.players.one").getString();
        }
        else //more players
        {
            String baseString = Component.translatable("phases-discord-rich-presence.multiplayer.players.other").getString();
            return baseString.replaceFirst("%playercount", String.valueOf(playerCount));
        }
    }

    //prints out debug stuff, mainly meant for advanced mode debugging
    public static void loggerStuff(String dimName, String item_name, String serverip)
    {
        if(PhaseDiscordConfig.enableDebug)
        {
            LOGGER.info("Advanced Mode Variables");
            LOGGER.info("Dimension Name - " + dimName);
            LOGGER.info("Item Name - " + item_name);
            LOGGER.info("Server IP - " + serverip);
            //LOGGER.info("Current Presence Details - " + builder.);
            //LOGGER.info("Current Presence State - " + activity.getState());
        }
    }
}
