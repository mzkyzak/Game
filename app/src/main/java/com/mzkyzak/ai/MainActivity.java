package com.mzkyzak.ai;

import android.animation.*;
import android.app.*;
import android.content.*;
import android.content.res.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.media.MediaPlayer;
import android.net.*;
import android.os.*;
import android.text.*;
import android.text.style.*;
import android.util.*;
import android.view.*;
import android.view.View.*;
import android.view.animation.*;
import android.webkit.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import com.mzkyzak.ai.databinding.*;
import java.io.*;
import java.text.*;
import java.util.*;
import java.util.Timer;
import java.util.TimerTask;
import java.util.regex.*;
import org.json.*;

public class MainActivity extends AppCompatActivity {
	
	private Timer _timer = new Timer();
	
	private MainBinding binding;
	private boolean isSenterOn = false;
	
	private TimerTask timer;
	private TimerTask loop;
	private MediaPlayer mp;
	
	@Override
	protected void onCreate(Bundle _savedInstanceState) {
		super.onCreate(_savedInstanceState);
		binding = MainBinding.inflate(getLayoutInflater());
		setContentView(binding.getRoot());
		initialize(_savedInstanceState);
		initializeLogic();
	}
	
	private void initialize(Bundle _savedInstanceState) {
	}
	
	private void initializeLogic() {
		// 1. CARI KOMPONEN AI MZKYZAK 
		final android.widget.Button btnKirim = findViewById(R.id.button_send);
		final android.widget.EditText inputPesan = findViewById(R.id.edittext_message);
		final android.widget.TextView riwayatChat = findViewById(R.id.textview_chat_history);
		final android.widget.ScrollView vscroll = findViewById(R.id.vscroll);
		
		// API KEY 
		
		final String apiKey = "AIzaSyBWBweHGdB6WAWtNr0aES1I_TfUVypTIME";
		
		// FITUR COPY 
		riwayatChat.setOnLongClickListener(new android.view.View.OnLongClickListener() {
			@Override
			public boolean onLongClick(android.view.View v) {
				android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(android.content.Context.CLIPBOARD_SERVICE);
				android.content.ClipData clip = android.content.ClipData.newPlainText("Chat AI", riwayatChat.getText().toString());
				clipboard.setPrimaryClip(clip);
				android.widget.Toast.makeText(getApplicationContext(), "Teks disalin!", android.widget.Toast.LENGTH_SHORT).show();
				return true;
			}
		});
		
		// SENSOR KLIK TOMBOL KIRIM
		btnKirim.setOnClickListener(new android.view.View.OnClickListener() {
			@Override
			public void onClick(android.view.View v) {
				final String userMessage = inputPesan.getText().toString();
				if(userMessage.trim().isEmpty()) return;
				
				final String riwayatLama = riwayatChat.getText().toString();
				riwayatChat.setText(riwayatLama + "\n\nAnda:\n" + userMessage + "\n\n⏳ mzkyzak Ai sedang berpikir...");
				
				inputPesan.setText("");
				btnKirim.setEnabled(false); 
				btnKirim.setText("...");
				
				vscroll.post(new Runnable() {
					@Override
					public void run() {
						vscroll.fullScroll(android.view.View.FOCUS_DOWN);
					}
				});
				
				// JALANKAN API GEMINI
				new Thread(new Runnable() {
					@Override
					public void run() {
						try {
							String urlString = "https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent";
							java.net.URL url = new java.net.URL(urlString);
							java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
							conn.setRequestMethod("POST");
							
							conn.setRequestProperty("Content-Type", "application/json");
							conn.setRequestProperty("x-goog-api-key", apiKey); 
							conn.setDoOutput(true);
							
							// Format JSON
							org.json.JSONObject jsonParam = new org.json.JSONObject();
							org.json.JSONArray contents = new org.json.JSONArray();
							org.json.JSONObject contentObj = new org.json.JSONObject();
							org.json.JSONArray parts = new org.json.JSONArray();
							org.json.JSONObject partObj = new org.json.JSONObject();
							
							partObj.put("text", userMessage);
							parts.put(partObj);
							contentObj.put("parts", parts);
							contents.put(contentObj);
							jsonParam.put("contents", contents);
							
							java.io.OutputStream os = conn.getOutputStream();
							os.write(jsonParam.toString().getBytes("UTF-8"));
							os.close();
							
							final int responseCode = conn.getResponseCode();
							java.io.InputStream inputStream;
							if (responseCode >= 200 && responseCode <= 299) {
								inputStream = conn.getInputStream();
							} else {
								inputStream = conn.getErrorStream();
							}
							
							java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(inputStream, "utf-8"));
							StringBuilder response = new StringBuilder();
							String line;
							while ((line = br.readLine()) != null) response.append(line.trim());
							br.close();
							
							if (responseCode < 200 || responseCode > 299) {
								throw new Exception("Error (" + responseCode + "): " + response.toString());
							}
							
							org.json.JSONObject jsonObject = new org.json.JSONObject(response.toString());
							String rawReply = jsonObject.getJSONArray("candidates")
							.getJSONObject(0)
							.getJSONObject("content")
							.getJSONArray("parts")
							.getJSONObject(0)
							.getString("text");
							
							final String reply = rawReply.replace("**", "");
							final String baseText = riwayatLama + "\n\nAnda:\n" + userMessage + "\n\nmzkyzak AI:\n";
							
							runOnUiThread(new Runnable() {
								@Override
								public void run() {
									riwayatChat.setText(baseText);
								}
							});
							
							for (int i = 0; i < reply.length(); i++) {
								final char huruf = reply.charAt(i);
								runOnUiThread(new Runnable() {
									@Override
									public void run() {
										riwayatChat.append(String.valueOf(huruf));
										vscroll.post(new Runnable() {
											@Override
											public void run() {
												vscroll.fullScroll(android.view.View.FOCUS_DOWN);
											}
										});
									}
								});
								try { Thread.sleep(15); } catch (Exception e) {}
							}
							
							runOnUiThread(new Runnable() {
								@Override
								public void run() {
									btnKirim.setEnabled(true);
									btnKirim.setText("KIRIM");
								}
							});
							
						} catch (final Exception e) {
							final String errorMsg = e.getMessage();
							runOnUiThread(new Runnable() {
								@Override
								public void run() {
									riwayatChat.setText(riwayatLama + "\n\nAnda:\n" + userMessage + "\n\n❌ [Terjadi Kesalahan]: " + errorMsg);
									btnKirim.setEnabled(true);
									btnKirim.setText("KIRIM");
								}
							});
						}
					}
				}).start();
			}
		});
		
	}
	
	@Override
	public void onPause() {
		super.onPause();
		
	}
	
	@Override
	public void onBackPressed() {
		android.app.AlertDialog.Builder dialog = new android.app.AlertDialog.Builder(this);
		dialog.setTitle("Keluar Aplikasi");
		dialog.setMessage("Apakah Anda yakin ingin keluar dari aplikasi mzkyzak AI?");
		
		// Tombol "Ya" untuk keluar
		dialog.setPositiveButton("Ya", new android.content.DialogInterface.OnClickListener() {
			@Override
			public void onClick(android.content.DialogInterface d, int w) {
				// Tampilkan pesan perpisahan 
				android.widget.Toast.makeText(getApplicationContext(), "Keluar aplikasi dari mzkyzak AI", android.widget.Toast.LENGTH_SHORT).show();
				
				// Menutup aplikasi 
				finishAffinity(); 
			}
		});
		
		// Tombol "Tidak" untuk batal keluar
		dialog.setNegativeButton("Tidak", new android.content.DialogInterface.OnClickListener() {
			@Override
			public void onClick(android.content.DialogInterface d, int w) {
				d.dismiss(); // Menutup kotak pesan dan kembali ke aplikasi
			}
		});
		
		// Tampilkan kotaknya ke layar
		dialog.show();
		
	}
}