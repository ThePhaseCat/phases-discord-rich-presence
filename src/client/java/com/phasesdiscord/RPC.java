package com.phasesdiscord;

import com.google.gson.JsonObject;
import com.jagrosh.discordipc.IPCClient;
import com.jagrosh.discordipc.IPCListener;
import com.jagrosh.discordipc.entities.ActivityType;
import com.jagrosh.discordipc.entities.Packet;
import com.jagrosh.discordipc.entities.RichPresence;
import com.jagrosh.discordipc.entities.User;

import phasesdiscordConfigStuff.PhaseDiscordConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

import static com.phasesdiscord.PhaseDiscordClient.LOGGER;

public class RPC
{
    static Minecraft client = Minecraft.getInstance();

    static String imageNameOverworldSingleplayer;

    static String imageNameNetherSingleplayer;

    static String imageNameEndSingleplayer;

    static String imageNameCustomSingleplayer;

    static String imageNameOverworldMultiplayer;

    static String imageNameNetherMultiplayer;

    static String imageNameEndMultiplayer;

    static String imageNameCustomMultiplayer;

    static String largeImageKey;
    static String menuSmallImageKey;

    static String customDimensionName = ""; //default value

    static long defaultAppID = 1147361100929708053L; //in order to check if the id matches
    static boolean usingDefaultAppID = true; //if the app id is the default one, then we can use the default image keys

    //new discord rpc stuff
    private static IPCClient ipcClient;
    private static volatile boolean ready = false;
    private static volatile boolean disconnected = false;
    private static long startTime;

    public static void start() {
        if(!PhaseDiscordConfig.discordEnable)
        {
            return; //they don't want to use my mod :(
        }

        Thread discordThread = new Thread(() -> {
            long finalAppID = Long.parseLong(PhaseDiscordConfig.discordAppID);
            if(finalAppID == defaultAppID)
            {
                usingDefaultAppID = true;
            }
            else
            {
                usingDefaultAppID = false;
            }
            startTime = System.currentTimeMillis() / 1000L;
            while(!Thread.currentThread().isInterrupted())
            {
                ready = false;
                disconnected = false;
                ipcClient = new IPCClient(finalAppID);
                ipcClient.setListener(createListener());

                try
                {
                    ipcClient.connect();
                } catch (Exception e)
                {
                    LOGGER.warn("Couldn't connect to Discord, trying again in a minute");
                    try
                    {
                        Thread.sleep(60000);
                    } catch (InterruptedException e1)
                    {
                        Thread.currentThread().interrupt();
                    }
                    continue;
                } catch (LinkageError e)
                {
                    LOGGER.error("oh jeez something really bad happened here huh", e);
                    return;
                }

                while(!Thread.currentThread().isInterrupted() && !disconnected)
                {
                    try
                    {
                        if(ready)
                        {
                            imageNameOverworldSingleplayer = PhaseDiscordConfig.advancedModeOverworldPicSingle;
                            imageNameNetherSingleplayer = PhaseDiscordConfig.advancedModeNetherPicSingle;
                            imageNameEndSingleplayer = PhaseDiscordConfig.advancedModeEndPicSingle;
                            imageNameCustomSingleplayer = PhaseDiscordConfig.advancedModeCustomPicSingle;

                            imageNameOverworldMultiplayer = PhaseDiscordConfig.advancedModeOverworldPicMult;
                            imageNameNetherMultiplayer = PhaseDiscordConfig.advancedModeNetherPicMult;
                            imageNameEndMultiplayer = PhaseDiscordConfig.advancedModeEndPicMult;
                            imageNameCustomMultiplayer = PhaseDiscordConfig.advancedModeCustomPicMult;

                            largeImageKey = PhaseDiscordConfig.advancedModeLargePic;
                            menuSmallImageKey = PhaseDiscordConfig.advancedModeMenuSmallImage;

                            RichPresence.Builder builder = new RichPresence.Builder();
                            builder.setActivityType(ActivityType.Playing).setStartTimestamp(startTime);

                            if(client.isLocalServer()) //singleplayer presence
                            {
                                singleplayerMainPresenceLogic(builder);
                            }
                            else if(client.getCurrentServer() != null) //multiplayer presence
                            {
                                multiplayerMainPresenceLogic(builder);
                            }
                            else //main menu presence
                            {
                                mainMenuMainPresenceLogic(builder);
                            }

                            ipcClient.sendRichPresence(builder.build());
                        }
                        Thread.sleep(PhaseDiscordConfig.discordRichPresenceUpdateRate);
                    } catch (InterruptedException e)
                    {
                        Thread.currentThread().interrupt();
                    } catch (Exception e)
                    {
                        LOGGER.error("failed to update discord rich presence", e);
                    }
                }

                try
                {
                    ipcClient.close();
                } catch (Exception ignored)
                {
                    //empty!
                }
            }
        });
        discordThread.setDaemon(true);
        discordThread.start();
    }

    //handles singleplayer presence logic
    public static void singleplayerMainPresenceLogic(RichPresence.Builder builder)
    {
        if(client.level != null)
        {
            String dimensionName = client.level.dimension().identifier().toString();
            String itemToDisplay = "";

            if(PhaseDiscordConfig.enableAdvancedMode) //advanced mode on
            {
                singleplayerAdvanced(builder, dimensionName);
            }
            else //simple mode
            {
                singleplayerBasic(builder, dimensionName);
            }
        }
    }

    public static void singleplayerBasic(RichPresence.Builder builder, String dimensionName)
    {
        String itemToDisplay = Helper.getHeldItem(false, client);
        builder.setDetails(itemToDisplay);

        setDimensionKey(false, dimensionName, builder, false, "not used");
        if(PhaseDiscordConfig.showPlayerHeadAndUsername)
        {
            Helper.updatePlayerHead(builder, client);
        }
        else
        {
            builder.setSmallImage("base", "Phase's Minecraft Discord Rich Presnece");
        }

        if(!PhaseDiscordConfig.showPaused)
        {
            builder.setState(Component.translatable("phases-discord-rich-presence.midnightconfig.mainAdvancedModeStateSingleplayerTextField").getString());
        }
        else
        {
            if(client.isPaused())
            {
                builder.setState(Component.translatable("phases-discord-rich-presence.midnightconfig.mainAdvancedModeStateSingleplayerPauseTextField").getString());
            }
            else
            {
                builder.setState(Component.translatable("phases-discord-rich-presence.midnightconfig.mainAdvancedModeStateSingleplayerTextField").getString());
            }
        }

        //debug logging
        Helper.loggerStuff(dimensionName, itemToDisplay, "singleplayer, not needed");
    }

    public static void singleplayerAdvanced(RichPresence.Builder builder, String dimensionName)
    {
        String itemToDisplay = Helper.getHeldItem(true, client);
        builder.setDetails(itemToDisplay);

        if(PhaseDiscordConfig.advancedModeShowPlayerHeadUser)
        {
            Helper.updatePlayerHead(builder, client);
        }
        else
        {
            Helper.updateSmallImageAdvancedMode(PhaseDiscordConfig.advancedModeLargePic, builder, false, "not used");
        }

        if(client.isPaused())
        {
            builder.setState(PhaseDiscordConfig.mainAdvancedModeStateSingleplayerPause);
        }
        else
        {
            builder.setState(PhaseDiscordConfig.mainAdvancedModeStateSingleplayer);
        }
        //set dimension stuff
        setDimensionKey(true, dimensionName, builder, false, "not used");

        //debug logging
        Helper.loggerStuff(dimensionName, itemToDisplay, "singleplayer, not needed");
    }

    //handles multiplayer presence logic
    public static void multiplayerMainPresenceLogic(RichPresence.Builder builder)
    {
        ServerData server = client.getCurrentServer();
        String dimensionName = client.level.dimension().identifier().toString();
        //DimensionType dimensionType = client.world.getDimension();
        //String dimensionName = dimensionType.toString();
        //String dimensionName = dimensionType.effects().toString();
        //LOGGER.info(dimensionName
        String serverName = server.name;
        String serverIP = server.ip.toUpperCase();

        if(PhaseDiscordConfig.enableAdvancedMode)
        {
            multiplayerAdvanced(builder, dimensionName, serverName, serverIP);
        }
        else //simple mode
        {
            multiplayerBasic(builder, server, dimensionName, serverName, serverIP);
        }
    }

    public static void multiplayerBasic(RichPresence.Builder builder, ServerData server, String dimensionName, String serverName, String serverIP)
    {
        String itemToDisplay = Helper.getHeldItem(false, client);
        builder.setDetails(itemToDisplay);
        if(PhaseDiscordConfig.enableServerIcon)
        {
            String imageLink = "https://api.mcsrvstat.us/icon/"+serverIP;

            String imageText = Helper.getSimpleMultiplayerKey(client.isPaused() && PhaseDiscordConfig.showPaused);
            Object[] imageTextArgs = Helper.getSimpleMultiplayerArgs(server, client.level.players().size());

            String imageParsed = Component.translatable(imageText).getString();
            if(PhaseDiscordConfig.enableServerName && PhaseDiscordConfig.enableServerPlayerCount)
            {
                imageParsed = imageParsed.replace("%serverip", String.valueOf(imageTextArgs[0])).replace("%playercount", String.valueOf(imageTextArgs[1]));
            }
            else if(PhaseDiscordConfig.enableServerName)
            {
                imageParsed = imageParsed.replace("%serverip", String.valueOf(imageTextArgs[0]));
            }
            else if(PhaseDiscordConfig.enableServerPlayerCount)
            {
                imageParsed = imageParsed.replace("%playercount", String.valueOf(imageTextArgs[0]));
            }

            builder.setLargeImage(imageLink, Component.translatable(imageParsed, imageTextArgs).getString());
        }
        else
        {
            setDimensionKey(false, dimensionName, builder, true, "not used");
        }

        if(PhaseDiscordConfig.showPlayerHeadAndUsername)
        {
            Helper.updatePlayerHead(builder, client);
        }
        else
        {
            builder.setSmallImage("base", "Phase's Minecraft Discord Rich Presence");
        }

        String stateKey = Helper.getSimpleMultiplayerKey(client.isPaused() && PhaseDiscordConfig.showPaused);
        Object[] args = Helper.getSimpleMultiplayerArgs(server, client.level.players().size());

        String stateParsed = Component.translatable(stateKey).getString();
        if(PhaseDiscordConfig.enableServerName && PhaseDiscordConfig.enableServerPlayerCount)
        {
            stateParsed = stateParsed.replace("%serverip", String.valueOf(args[0])).replace("%playercount", String.valueOf(args[1]));
        }
        else if(PhaseDiscordConfig.enableServerName)
        {
            stateParsed = stateParsed.replace("%serverip", String.valueOf(args[0]));
        }
        else if(PhaseDiscordConfig.enableServerPlayerCount)
        {
            stateParsed = stateParsed.replace("%playercount", String.valueOf(args[0]));
        }

        builder.setState(Component.translatable(stateParsed, args).getString());

        //debug logging
        Helper.loggerStuff(dimensionName, itemToDisplay, serverIP);
    }

    public static void multiplayerAdvanced(RichPresence.Builder builder, String dimensionName, String serverName, String serverIP)
    {
        String itemToDisplay = Helper.getHeldItem(true, client);
        builder.setDetails(itemToDisplay);

        if(PhaseDiscordConfig.advancedModeShowPlayerHeadUser)
        {
            Helper.updatePlayerHead(builder, client);
        }
        else
        {
            Helper.updateSmallImageAdvancedMode(PhaseDiscordConfig.advancedModeLargePic, builder, true, serverIP);
        }

        String stateParsed;
        if(client.isPaused())
        {
            stateParsed = PhaseDiscordConfig.mainAdvancedModeStateMultiplayerPause.replaceFirst("%serverip", serverIP);
        }
        else
        {
            stateParsed = PhaseDiscordConfig.mainAdvancedModeStateMultiplayer.replaceFirst("%serverip", serverIP);
        }
        stateParsed = stateParsed.replaceFirst("%playercount", String.valueOf(client.level.players().size()));
        stateParsed = stateParsed.replaceFirst("%servername", serverName);
        stateParsed = stateParsed.replaceFirst("%rpc", serverIP);
        stateParsed = stateParsed.replaceFirst("%rpc", String.valueOf(client.level.players().size()));
        builder.setState(stateParsed);

        //set dimension stuff
        setDimensionKey(true, dimensionName, builder, true, serverIP);

        //debug logging
        Helper.loggerStuff(dimensionName, itemToDisplay, serverIP);
    }

    public static void mainMenuMainPresenceLogic(RichPresence.Builder builder)
    {
        if(PhaseDiscordConfig.enableAdvancedMode) //advanced mode
        {
            mainMenuAdvanced(builder);
        }
        else //simple mode
        {
            mainMenuBasic(builder);
        }
    }

    public static void mainMenuBasic(RichPresence.Builder builder)
    {
        builder.setLargeImage("base", "Phase's Minecraft Discord Rich Presence");
        builder.setDetails(Component.translatable("phases-discord-rich-presence.midnightconfig.advancedModeMainMenuTextTextField").getString());
        if(PhaseDiscordConfig.showPlayerHeadAndUsername)
        {
            Helper.updatePlayerHead(builder, client);
        }
        builder.setState("Phase's Minecraft Discord Rich Presence");
    }

    public static void mainMenuAdvanced(RichPresence.Builder builder)
    {
        //main menu large image error handle
        if(Helper.checkIfImageKeyIsValid(largeImageKey, false))
        {
            //activity.assets().setLargeImage("https://api.mcsrvstat.us/icon/mc.hypixel.net");
            builder.setLargeImage(largeImageKey, PhaseDiscordConfig.advancedModeLargeText);
        }
        else
        {
            builder.setLargeImage("fallback", PhaseDiscordConfig.advancedModeLargeText);
        }

        if(PhaseDiscordConfig.advancedModeChangeMainMenuText)
        {
            builder.setDetails(PhaseDiscordConfig.advancedModeMainMenuText);
        }
        else
        {
            builder.setDetails(Component.translatable("phases-discord-rich-presence.midnightconfig.advancedModeMainMenuTextTextField").getString());
        }

        if(PhaseDiscordConfig.advancedModeShowPlayerHeadUser)
        {
            Helper.updatePlayerHead(builder, client);
        }
        else
        {
            Helper.updateSmallImageAdvancedMode(PhaseDiscordConfig.advancedModeMenuSmallImage, builder, false, "");
        }

        builder.setState(PhaseDiscordConfig.advancedModeMainMenuState);
    }

    //sets the assets in the presence to the correct dimension
    public static void setDimensionKey(boolean inAdvancedMode, String dimensionName, RichPresence.Builder builder, boolean inMultiplayer, String serverIP)
    {
        String largeImageKey = "";
        String largeImageText = "";

        if(inAdvancedMode)
        {
            switch(dimensionName)
            {
                case "minecraft:overworld":
                    largeImageKey = Helper.getAdvancedModeImageKey(inMultiplayer, imageNameOverworldMultiplayer, imageNameOverworldSingleplayer, serverIP);
                    largeImageText = PhaseDiscordConfig.advancedModeDimensionOverworld;
                    break;
                case "minecraft:the_nether":
                    largeImageKey = Helper.getAdvancedModeImageKey(inMultiplayer, imageNameNetherMultiplayer, imageNameNetherSingleplayer, serverIP);
                    largeImageText = PhaseDiscordConfig.advancedModeDimensionNether;
                    break;
                case "minecraft:the_end":
                    largeImageKey = Helper.getAdvancedModeImageKey(inMultiplayer, imageNameEndMultiplayer, imageNameEndSingleplayer, serverIP);
                    largeImageText = PhaseDiscordConfig.advancedModeDimensionEnd;
                    break;
                default: //custom dimension
                    customDimensionName = dimensionName.replace("minecraft:", "");
                    largeImageKey = Helper.getAdvancedModeImageKey(inMultiplayer, imageNameCustomMultiplayer, imageNameCustomSingleplayer, serverIP);
                    largeImageText = PhaseDiscordConfig.advancedModeDimensionCustom.replace("{dimension_name}", customDimensionName);
                    break;
            }
        }
        else
        {
            if(!PhaseDiscordConfig.enableDimension)
            {
                largeImageKey = "void";
                largeImageText = "Minecraft";
            }
            else
            {
                switch(dimensionName)
                {
                    case "minecraft:overworld":
                        largeImageKey = "overworld";
                        largeImageText = Component.translatable("phases-discord-rich-presence.midnightconfig.advancedModeDimensionOverworldTextField").getString();
                        break;
                    case "minecraft:the_nether":
                        largeImageKey = "nether";
                        largeImageText = Component.translatable("phases-discord-rich-presence.midnightconfig.advancedModeDimensionNetherTextField").getString();
                        break;
                    case "minecraft:the_end":
                        largeImageKey = "the_end";
                        largeImageText = Component.translatable("phases-discord-rich-presence.midnightconfig.advancedModeDimensionEndTextField").getString();
                        break;
                    default: //custom dimension
                        largeImageKey = "void";
                        if(!PhaseDiscordConfig.enableCustomDimensionSupport)
                        {
                            largeImageText = "In ???";
                        }
                        else
                        {
                            customDimensionName = dimensionName.replace("minecraft:", "");
                            largeImageText = "In " + customDimensionName + " Dimension";
                        }
                        break;
                }
            }
        }

        builder.setLargeImage(largeImageKey, largeImageText);
    }

    private static IPCListener createListener()
    {
        return new IPCListener() {
            @Override
            public void onPacketSent(IPCClient ipcClient, Packet packet) {

            }

            @Override
            public void onPacketReceived(IPCClient ipcClient, Packet packet) {

            }

            @Override
            public void onActivityJoin(IPCClient ipcClient, String s) {

            }

            @Override
            public void onActivitySpectate(IPCClient ipcClient, String s) {

            }

            @Override
            public void onActivityJoinRequest(IPCClient ipcClient, String s, User user) {

            }

            @Override
            public void onReady(IPCClient ipcClient) {
                ready = true;
            }

            @Override
            public void onClose(IPCClient ipcClient, JsonObject jsonObject) {
                ready = false;
                disconnected = true;
            }

            @Override
            public void onDisconnect(IPCClient ipcClient, Throwable throwable) {
                ready = false;
                disconnected = true;
            }
        };
    }
}
