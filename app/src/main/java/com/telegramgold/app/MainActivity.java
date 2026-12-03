package com.telegramgold.app;

import android.app.*;
import android.os.*;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import org.json.*;
import java.net.*;
import java.io.*;

public class MainActivity extends Activity {

    final String API = "https://api.telegram.org/bot";
    final int BG = Color.rgb(15,15,15);
    final int GOLD = Color.rgb(212,175,55);

    String token = "";
    EditText input;
    LinearLayout root, messages;
    ScrollView scroll;
    String selectedChat = "";

    Handler handler = new Handler();
    int offset = 0;
    boolean polling = false;

    public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        token = getPreferences(0).getString("token", "");

        showHome();
    }

    TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(GOLD);
        t.setTextSize(size);
        t.setPadding(16,14,16,14);
        return t;
    }

    void base(String title) {
        root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(BG);
        root.addView(text(title,25));
        setContentView(root);
    }

    Button button(String name, Runnable r) {
        Button b = new Button(this);
        b.setText(name);
        b.setTextColor(Color.BLACK);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(GOLD));
        b.setOnClickListener(v -> r.run());
        return b;
    }

    void showHome() {
        base("✦ TELEGRAM GOLD");

        root.addView(text("BOT MESSENGER",14));

        input = new EditText(this);
        input.setHint("Bot Token");
        input.setHintTextColor(Color.GRAY);
        input.setTextColor(Color.WHITE);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setText(token);
        root.addView(input);

        root.addView(button("CONNECT BOT", () -> {
            token = input.getText().toString().trim();

            if (token.isEmpty()) {
                toast("Token ворид кунед");
                return;
            }

            new Thread(() -> {
                try {
                    JSONObject result = request("getMe", null);
                    if (result.optBoolean("ok")) {
                        getPreferences(0).edit()
                                .putString("token", token).apply();

                        runOnUiThread(() -> showChats());
                    } else {
                        runOnUiThread(() -> toast("Token нодуруст аст"));
                    }
                } catch(Exception e) {
                    runOnUiThread(() -> toast("Connection error"));
                }
            }).start();
        }));

        root.addView(text(
                "Secure local token storage\nTelegram Bot API Messenger",14));
    }

    JSONObject request(String method, JSONObject data) throws Exception {
        URL url = new URL(API + token + "/" + method);
        HttpURLConnection c = (HttpURLConnection)url.openConnection();
        c.setRequestMethod(data == null ? "GET" : "POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);

        if(data != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/json");
            c.getOutputStream().write(data.toString().getBytes("UTF-8"));
        }

        InputStream is = c.getResponseCode() < 400 ?
                c.getInputStream() : c.getErrorStream();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;

        while((n=is.read(buffer))!=-1) out.write(buffer,0,n);

        c.disconnect();
        return new JSONObject(out.toString("UTF-8"));
    }

    void showChats() {
        polling = false;
        base("✦ TELEGRAM GOLD");

        root.addView(text("Connected bot",14));
        root.addView(button("REFRESH CHATS", () -> loadUpdates()));
        root.addView(button("DISCONNECT", () -> {
            polling = false;
            token = "";
            getPreferences(0).edit().remove("token").apply();
            showHome();
        }));

        root.addView(text("Recent conversations",18));

        messages = new LinearLayout(this);
        messages.setOrientation(1);

        ScrollView list = new ScrollView(this);
        list.addView(messages);
        root.addView(list, new LinearLayout.LayoutParams(-1,0,1));

        loadUpdates();
    }

    void loadUpdates() {
        new Thread(() -> {
            try {
                JSONObject result = request("getUpdates", null);
                JSONArray updates = result.optJSONArray("result");

                runOnUiThread(() -> {
                    messages.removeAllViews();

                    if(updates == null || updates.length()==0) {
                        messages.addView(text(
                                "Ҳоло паёми нав нест.\nКорбар бояд аввал ботро Start кунад.",
                                14));
                        return;
                    }

                    for(int i=0;i<updates.length();i++) {
                        JSONObject u = updates.optJSONObject(i);
                        offset = Math.max(offset,
                                u.optInt("update_id")+1);

                        JSONObject msg = u.optJSONObject("message");
                        if(msg == null) msg = u.optJSONObject("channel_post");
                        if(msg == null) continue;

                        JSONObject chat = msg.optJSONObject("chat");
                        if(chat == null) continue;

                        String id = chat.optString("id");
                        String name = chat.optString("title",
                                chat.optString("first_name","User"));

                        String body = msg.optString("text","[Media]");

                        Button item = button(name + "  |  " + body,
                                () -> openChat(id,name));

                        messages.addView(item);
                    }
                });

            } catch(Exception e) {
                runOnUiThread(() -> toast("Хатои пайвастшавӣ"));
            }
        }).start();
    }

    void openChat(String id,String name) {
        selectedChat = id;
        base("‹ " + name);

        EditText message = new EditText(this);
        message.setHint("Write a message...");
        message.setTextColor(Color.WHITE);
        message.setHintTextColor(Color.GRAY);

        root.addView(message);
        root.addView(button("SEND MESSAGE", () -> {
            String value = message.getText().toString().trim();
            if(value.isEmpty()) return;

            new Thread(() -> {
                try {
                    JSONObject data = new JSONObject();
                    data.put("chat_id",selectedChat);
                    data.put("text",value);

                    JSONObject result = request("sendMessage",data);

                    runOnUiThread(() -> {
                        if(result.optBoolean("ok")) {
                            message.setText("");
                            toast("Message sent");
                        } else toast("Send failed");
                    });
                } catch(Exception e) {
                    runOnUiThread(() -> toast("Error"));
                }
            }).start();
        }));

        root.addView(button("BACK TO CHATS", () -> showChats()));
    }

    void toast(String s) {
        Toast.makeText(this,s,Toast.LENGTH_SHORT).show();
    }
}
