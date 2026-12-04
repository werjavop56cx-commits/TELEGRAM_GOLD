package com.telegramgold.app;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import android.text.InputType;

import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {

    final String API = "https://api.telegram.org/bot";
    final int BG = Color.rgb(13,16,22);
    final int PANEL = Color.rgb(24,29,38);
    final int GOLD = Color.rgb(225,185,65);
    final int WHITE = Color.WHITE;
    final int MUTED = Color.rgb(155,165,180);
    final int GREEN = Color.rgb(70,190,130);

    volatile String token = "";
    volatile boolean polling = false;

    String botName = "TELEGRAM GOLD";
    String selectedChat = "";

    int offset = 0;

    LinearLayout root;
    LinearLayout chatList;
    LinearLayout messageList;
    ScrollView messageScroll;
    TextView statusText;

    EditText tokenInput;
    EditText searchInput;

    Handler handler = new Handler();

    LinkedHashMap<String, ChatData> chats = new LinkedHashMap<>();
    LinkedHashMap<String, ChannelData> channels = new LinkedHashMap<>();
    long botId = 0;

    class ChannelData {
        String id;
        String name;
        String adminStatus = "Санҷида нашудааст";
        ArrayList<String> posts = new ArrayList<>();

        ChannelData(String i, String n) {
            id = i;
            name = n;
        }
    }

    class ChatData {
        String id;
        String name;
        String lastMessage = "";
        ArrayList<ChatMessage> messages = new ArrayList<>();

        ChatData(String i, String n) {
            id = i;
            name = n;
        }
    }

    class ChatMessage {
        String text;
        boolean outgoing;

        ChatMessage(String t, boolean o) {
            text = t;
            outgoing = o;
        }
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        token = getPreferences(0).getString("token", "");
        offset = getPreferences(0).getInt("offset", 0);

        showHome();
    }

    int dp(float value) {
        return (int)(value * getResources().getDisplayMetrics().density);
    }

    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    TextView text(String value, int size, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(12),dp(10),dp(12),dp(10));
        return t;
    }

    TextView title(String value) {
        TextView t = text(value,23,GOLD);
        t.setTypeface(null,Typeface.BOLD);
        return t;
    }

    Button button(String value, Runnable action) {
        Button b = new Button(this);
        b.setText(value);
        b.setTextColor(Color.BLACK);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setTypeface(null,Typeface.BOLD);
        b.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(GOLD)
        );
        b.setOnClickListener(v -> action.run());
        return b;
    }

    EditText edit(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(WHITE);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setPadding(dp(15),dp(12),dp(15),dp(12));
        e.setBackground(shape(PANEL,14));
        return e;
    }

    void base() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        setContentView(root);
    }

    void header(String name, String subtitle) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8),dp(8),dp(8),dp(5));

        TextView t = title(name);
        box.addView(t);

        TextView sub = text(subtitle,12,MUTED);
        box.addView(sub);

        root.addView(box);
    }

    void showHome() {
        polling = false;
        base();

        View space = new View(this);
        root.addView(space,new LinearLayout.LayoutParams(1,dp(55)));

        TextView logo = title("✦ TELEGRAM GOLD");
        logo.setTextSize(29);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo);

        TextView sub = text(
            "YOUR GOLDEN TELEGRAM BOT MESSENGER",
            12,GOLD
        );
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        View gap = new View(this);
        root.addView(gap,new LinearLayout.LayoutParams(1,dp(35)));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18),dp(20),dp(18),dp(20));
        card.setBackground(shape(PANEL,20));

        LinearLayout.LayoutParams cp =
            new LinearLayout.LayoutParams(-1,-2);
        cp.setMargins(dp(18),0,dp(18),0);

        root.addView(card,cp);

        TextView heading = text("CONNECT YOUR BOT",19,GOLD);
        heading.setTypeface(null,Typeface.BOLD);
        card.addView(heading);

        card.addView(text(
            "Барои пайваст шудан Token-и боти Telegram-ро ворид кун.",
            13,MUTED
        ));

        tokenInput = edit("123456:ABC-Your-Bot-Token");
        tokenInput.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );
        tokenInput.setText(token);
        card.addView(tokenInput);

        View gap2 = new View(this);
        card.addView(gap2,new LinearLayout.LayoutParams(1,dp(15)));

        card.addView(button("CONNECT BOT  ➜", () -> connectBot()));

        root.addView(text(
            "🔒 Token дар телефони ту нигоҳ дошта мешавад.\n\n" +
            "Ин барнома бо Telegram Bot API кор мекунад, " +
            "на бо аккаунти шахсии Telegram.",
            12,MUTED
        ));

        if (!token.isEmpty()) {
            root.addView(button("OPEN CHATS", () -> {
                showChats();
                startPolling();
            }));
        }
    }

    void connectBot() {
        String entered = tokenInput.getText().toString().trim();

        if (entered.isEmpty()) {
            toast("Token-ро ворид кун");
            return;
        }

        token = entered;
        toast("Пайвастшавӣ...");

        new Thread(() -> {
            try {
                JSONObject result = request("getMe",null);

                if (result.optBoolean("ok")) {
                    JSONObject user = result.optJSONObject("result");

                    botName = user == null
                        ? "TELEGRAM GOLD"
                        : user.optString("first_name","TELEGRAM GOLD");

                    if (user != null) botId = user.optLong("id");

                    getPreferences(0).edit()
                        .putString("token",token)
                        .apply();

                    runOnUiThread(() -> {
                        chats.clear();
                        offset = 0;
                        getPreferences(0).edit()
                            .putInt("offset",0).apply();

                        showChats();
                        startPolling();
                        toast("Бот пайваст шуд ✓");
                    });

                } else {
                    runOnUiThread(() -> toast("Token нодуруст аст"));
                }

            } catch(Exception e) {
                runOnUiThread(() -> toast("Хатои интернет ё сервер"));
            }
        }).start();
    }

    JSONObject request(String method, JSONObject data)
        throws Exception {

        return request(method,data,"");
    }

    JSONObject request(String method, JSONObject data,String query)
        throws Exception {

        URL url = new URL(API + token + "/" + method + query);

        HttpURLConnection c =
            (HttpURLConnection)url.openConnection();

        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestMethod(data == null ? "GET" : "POST");

        if (data != null) {
            c.setDoOutput(true);
            c.setRequestProperty(
                "Content-Type","application/json; charset=UTF-8"
            );

            try (OutputStream os = c.getOutputStream()) {
                os.write(data.toString().getBytes("UTF-8"));
            }
        }

        int code = c.getResponseCode();

        InputStream is = code < 400
            ? c.getInputStream()
            : c.getErrorStream();

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        if (is != null) {
            byte[] buffer = new byte[4096];
            int n;

            while ((n = is.read(buffer)) != -1) {
                out.write(buffer,0,n);
            }
            is.close();
        }

        c.disconnect();

        return new JSONObject(out.toString("UTF-8"));
    }

    void showChats() {
        base();

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(dp(8),dp(5),dp(8),dp(5));

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView logo = title("✦ GOLD");
        row.addView(logo,new LinearLayout.LayoutParams(0,-2,1));

        Button channelButton = button("📢 CHANNELS",() -> showChannels());
        row.addView(channelButton);

        Button settings = button("⚙",() -> showSettings());
        row.addView(settings);

        top.addView(row);

        statusText = text("● Connected: " + botName,12,GREEN);
        top.addView(statusText);

        searchInput = edit("⌕ Search chats...");
        top.addView(searchInput);

        searchInput.addTextChangedListener(
            new android.text.TextWatcher() {
                public void beforeTextChanged(
                    CharSequence s,int a,int c,int f) {}

                public void onTextChanged(
                    CharSequence s,int start,int before,int count) {
                    renderChats();
                }

                public void afterTextChanged(
                    android.text.Editable e) {}
            }
        );

        root.addView(top);

        TextView heading = text("MESSAGES",14,GOLD);
        heading.setTypeface(null,Typeface.BOLD);
        root.addView(heading);

        ScrollView scroll = new ScrollView(this);
        chatList = new LinearLayout(this);
        chatList.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(chatList);

        root.addView(scroll,new LinearLayout.LayoutParams(
            -1,0,1
        ));

        renderChats();
    }

    void renderChats() {
        if (chatList == null) return;

        chatList.removeAllViews();

        String query = searchInput == null
            ? ""
            : searchInput.getText().toString().toLowerCase();

        for (ChatData chat : chats.values()) {
            if (!chat.name.toLowerCase().contains(query) &&
                !chat.lastMessage.toLowerCase().contains(query)) {
                continue;
            }

            LinearLayout item = new LinearLayout(this);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(8),dp(8),dp(8),dp(8));
            item.setBackground(shape(PANEL,15));

            LinearLayout.LayoutParams ip =
                new LinearLayout.LayoutParams(-1,-2);
            ip.setMargins(dp(8),dp(4),dp(8),dp(4));

            TextView avatar = text("✦",22,GOLD);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(shape(BG,50));

            item.addView(avatar,new LinearLayout.LayoutParams(
                dp(52),dp(52)
            ));

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);

            TextView name = text(chat.name,16,WHITE);
            name.setTypeface(null,Typeface.BOLD);

            TextView last = text(
                chat.lastMessage.isEmpty()
                    ? "Паём нест"
                    : chat.lastMessage,
                13,MUTED
            );

            details.addView(name);
            details.addView(last);

            item.addView(details,new LinearLayout.LayoutParams(
                0,-2,1
            ));

            item.setOnClickListener(v ->
                openChat(chat.id)
            );

            chatList.addView(item,ip);
        }

        if (chatList.getChildCount() == 0) {
            TextView empty = text(
                "Ҳоло чат нест.\n\n" +
                "Корбар бояд аввал ба боти ту /start фиристад.\n" +
                "Баъд паёми ӯ дар ин ҷо пайдо мешавад.",
                15,MUTED
            );
            empty.setGravity(Gravity.CENTER);
            chatList.addView(empty);
        }
    }

    void showChannels() {
        base();
        header("📢 CHANNELS","Каналҳои шинохташудаи бот");

        root.addView(button("‹ BACK TO CHATS",() -> showChats()));

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);

        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        if (channels.isEmpty()) {
            TextView empty = text(
                "Ҳоло канал ёфт нашуд.\n\n" +
                "Бот бояд дар канал админ бошад ва навсозии channel_post гирад.\n" +
                "Постҳои нав баъд аз пайвастшавӣ пайдо мешаванд.",
                14,MUTED
            );
            empty.setGravity(Gravity.CENTER);
            list.addView(empty);
        }

        for (ChannelData channel : channels.values()) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(12),dp(10),dp(12),dp(10));
            item.setBackground(shape(PANEL,14));

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(dp(8),dp(5),dp(8),dp(5));

            item.addView(text("📢 " + channel.name,17,WHITE));
            item.addView(text(
                "ID: " + channel.id + "\nВазъият: " +
                channel.adminStatus + "\nПостҳои гирифташуда: " +
                channel.posts.size(),
                12,MUTED
            ));

            item.setOnClickListener(v -> openChannel(channel.id));
            list.addView(item,lp);
        }
    }

    void renderChannels() {
        if (root != null) {
            // Рӯйхат ҳангоми кушода будани бахши каналҳо нав мешавад.
            // Барои навсозӣ тугмаи CHANNELS-ро боз пахш кардан мумкин аст.
        }
    }

    void openChannel(String id) {
        ChannelData channel = channels.get(id);
        if (channel == null) return;

        base();
        header(channel.name,"ID: " + channel.id);

        root.addView(text(
            "Вазъияти бот: " + channel.adminStatus,
            13,GREEN
        ));

        root.addView(button("‹ BACK TO CHANNELS",() -> showChannels()));

        ScrollView scroll = new ScrollView(this);
        LinearLayout posts = new LinearLayout(this);
        posts.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(posts);

        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        if (channel.posts.isEmpty()) {
            posts.addView(text(
                "Ҳоло пост гирифта нашудааст. Постҳои нав дар ин ҷо пайдо мешаванд.",
                14,MUTED
            ));
        }

        for (String post : channel.posts) {
            TextView item = text(post,15,WHITE);
            item.setBackground(shape(PANEL,14));

            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(dp(8),dp(5),dp(8),dp(5));
            posts.addView(item,lp);
        }
    }

    void startPolling() {
        if (polling || token.isEmpty()) return;

        polling = true;

        new Thread(() -> {
            while (polling) {
                try {
                    String query = "?offset=" + offset +
                        "&timeout=20";

                    JSONObject result =
                        request("getUpdates",null,query);

                    if (!result.optBoolean("ok")) {
                        Thread.sleep(3000);
                        continue;
                    }

                    JSONArray updates =
                        result.optJSONArray("result");

                    if (updates == null) continue;

                    for (int i=0;i<updates.length();i++) {
                        JSONObject update =
                            updates.optJSONObject(i);

                        if (update == null) continue;

                        offset = Math.max(
                            offset,
                            update.optInt("update_id") + 1
                        );

                        getPreferences(0).edit()
                            .putInt("offset",offset)
                            .apply();

                        JSONObject membership =
                            update.optJSONObject("my_chat_member");

                        if (membership != null) {
                            JSONObject memberChat =
                                membership.optJSONObject("chat");

                            JSONObject newMember =
                                membership.optJSONObject("new_chat_member");

                            if (memberChat != null &&
                                "channel".equals(memberChat.optString("type"))) {

                                String cid = memberChat.optString("id");
                                String cname = memberChat.optString("title","Channel");

                                ChannelData channel = channels.get(cid);
                                if (channel == null) {
                                    channel = new ChannelData(cid,cname);
                                    channels.put(cid,channel);
                                }

                                if (newMember != null) {
                                    channel.adminStatus =
                                        newMember.optString("status","unknown");
                                }

                                runOnUiThread(() -> renderChannels());
                            }
                        }

                        boolean isChannelPost = update.has("channel_post");

                        JSONObject msg =
                            update.optJSONObject("message");

                        if (msg == null) {
                            msg = update.optJSONObject("channel_post");
                        }

                        if (msg == null) continue;

                        JSONObject chat =
                            msg.optJSONObject("chat");

                        if (chat == null) continue;

                        String id = chat.optString("id");

                        String name = chat.optString(
                            "title",
                            chat.optString(
                                "first_name",
                                chat.optString("username","Telegram User")
                            )
                        );

                        String body = msg.optString(
                            "text",
                            msg.optString("caption","[Media]")
                        );

                        if (isChannelPost &&
                            "channel".equals(chat.optString("type"))) {

                            ChannelData channel = channels.get(id);

                            if (channel == null) {
                                channel = new ChannelData(id,name);
                                channels.put(id,channel);
                            }

                            channel.name = name;
                            channel.posts.add(0,body);

                            if (channel.posts.size() > 100) {
                                channel.posts.remove(channel.posts.size()-1);
                            }

                            runOnUiThread(() -> renderChannels());
                        }

                        ChatData data = chats.get(id);

                        if (data == null) {
                            data = new ChatData(id,name);
                            chats.put(id,data);
                        }

                        data.name = name;
                        data.lastMessage = body;
                        data.messages.add(
                            new ChatMessage(body,false)
                        );

                        ChatData finalData = data;

                        runOnUiThread(() -> {
                            if (selectedChat.equals(finalData.id)) {
                                renderMessages();
                            } else {
                                renderChats();
                            }
                        });
                    }

                } catch(Exception e) {
                    try {
                        Thread.sleep(3000);
                    } catch(Exception ignored) {}
                }
            }
        }).start();
    }

    void openChat(String id) {
        selectedChat = id;

        ChatData chat = chats.get(id);
        if (chat == null) return;

        base();

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(5),dp(5),dp(5),dp(5));

        Button back = button("‹",() -> {
            selectedChat = "";
            showChats();
        });

        top.addView(back);

        LinearLayout nameBox = new LinearLayout(this);
        nameBox.setOrientation(LinearLayout.VERTICAL);

        nameBox.addView(text(chat.name,18,WHITE));
        nameBox.addView(text("Telegram Bot Chat",11,GREEN));

        top.addView(nameBox,new LinearLayout.LayoutParams(
            0,-2,1
        ));

        root.addView(top);

        messageScroll = new ScrollView(this);
        messageList = new LinearLayout(this);
        messageList.setOrientation(LinearLayout.VERTICAL);
        messageList.setPadding(dp(8),dp(10),dp(8),dp(10));

        messageScroll.addView(messageList);

        root.addView(messageScroll,new LinearLayout.LayoutParams(
            -1,0,1
        ));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(dp(5),dp(5),dp(5),dp(5));

        EditText input = edit("Write a message...");

        bottom.addView(input,new LinearLayout.LayoutParams(
            0,-2,1
        ));

        Button send = button("➤",() -> {
            String value = input.getText().toString().trim();

            if (value.isEmpty()) return;

            sendMessage(id,value,input);
        });

        bottom.addView(send);

        root.addView(bottom);

        renderMessages();
    }

    void renderMessages() {
        if (messageList == null) return;

        ChatData chat = chats.get(selectedChat);
        if (chat == null) return;

        messageList.removeAllViews();

        for (ChatMessage msg : chat.messages) {
            LinearLayout line = new LinearLayout(this);
            line.setGravity(
                msg.outgoing
                    ? Gravity.RIGHT
                    : Gravity.LEFT
            );

            TextView bubble = text(
                msg.text,
                15,
                WHITE
            );

            bubble.setMaxWidth(
                (int)(getResources().getDisplayMetrics().widthPixels * 0.78)
            );

            bubble.setBackground(shape(
                msg.outgoing
                    ? Color.rgb(105,83,34)
                    : PANEL,
                16
            ));

            LinearLayout.LayoutParams bp =
                new LinearLayout.LayoutParams(-2,-2);

            bp.setMargins(dp(4),dp(4),dp(4),dp(4));

            line.addView(bubble,bp);
            messageList.addView(line);
        }

        messageScroll.post(() ->
            messageScroll.fullScroll(View.FOCUS_DOWN)
        );
    }

    void sendMessage(
        String chatId,
        String value,
        EditText input
    ) {
        input.setEnabled(false);

        new Thread(() -> {
            try {
                JSONObject data = new JSONObject();
                data.put("chat_id",chatId);
                data.put("text",value);

                JSONObject result =
                    request("sendMessage",data);

                runOnUiThread(() -> {
                    input.setEnabled(true);

                    if (result.optBoolean("ok")) {
                        ChatData chat = chats.get(chatId);

                        if (chat != null) {
                            chat.messages.add(
                                new ChatMessage(value,true)
                            );
                            chat.lastMessage = value;
                        }

                        input.setText("");
                        renderMessages();
                    } else {
                        toast("Паём фиристода нашуд");
                    }
                });

            } catch(Exception e) {
                runOnUiThread(() -> {
                    input.setEnabled(true);
                    toast("Хатои интернет");
                });
            }
        }).start();
    }

    void showSettings() {
        base();

        header("⚙ SETTINGS","TELEGRAM GOLD");

        root.addView(text("Bot: " + botName,15,WHITE));

        root.addView(button("BACK TO CHATS",() -> showChats()));

        root.addView(button("CHANGE BOT TOKEN",() -> {
            polling = false;
            showHome();
        }));

        root.addView(button("DISCONNECT BOT",() -> {
            polling = false;
            token = "";
            offset = 0;
            selectedChat = "";
            chats.clear();

            getPreferences(0).edit()
                .clear()
                .apply();

            showHome();
        }));

        root.addView(text(
            "TELEGRAM GOLD\nBot API Messenger",
            12,MUTED
        ));
    }

    @Override
    public void onBackPressed() {
        if (!selectedChat.isEmpty()) {
            selectedChat = "";
            showChats();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        polling = false;
        super.onDestroy();
    }

    void toast(String value) {
        Toast.makeText(
            this,value,Toast.LENGTH_SHORT
        ).show();
    }
}
