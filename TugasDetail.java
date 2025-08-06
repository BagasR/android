package com.example.app_jadwaltugas;
import android.Manifest;
import android.app.DatePickerDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class TugasDetail extends AppCompatActivity {
    SharedPreferences sharedpreferences;
    EditText txt1;
    EditText txt2;
    EditText txt3;
    EditText txt4;
    LinearLayout txt1_layout;
    LinearLayout txt2_layout;
    LinearLayout txt3_layout;
    LinearLayout txt4_layout;
    TextView txt_upload_tugas;
    String id = "";
    String nama = "";
    String nomor = "";
    String user_tipe = "";
    String encryptedFileName = "";
    String finalCom = "";
    String kumpul = "";
    private int STORAGE_PERMISSION_CODE = 101;
    private static final String TAG = "TeacherActivity";
    private KeyPair keyPair = null;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ProgressBar progressBar;
    Button btn_upload;
    Uri fileUri;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    // Izin diberikan, kita bisa lanjutkan
                } else {
                    // Izin ditolak, beri tahu pengguna bahwa fitur tidak akan berjalan
                }
            });
    private final ActivityResultLauncher<String[]> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    fileUri = uri;
                    String originalFileName = getFileNameFromUri(fileUri);
                    encryptedFileName = originalFileName + ".enc";
                    if (kumpul.equals("true"))
                    {
                        encryptAndUploadFile();
                    }
                } else {
                    setUiLoading(false, "Silakan pilih file untuk dienkripsi");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sharedpreferences = getSharedPreferences(Config.SHARED_PREFS, Context.MODE_PRIVATE);
        nama = sharedpreferences.getString("nama", "");
        nomor = sharedpreferences.getString("nomor", "");
        user_tipe = sharedpreferences.getString("tipe", "");
        id = getIntent().getStringExtra("id");
        kumpul = getIntent().getStringExtra("kumpul");
        System.out.println("kumpul: " + kumpul);
        setContentView(R.layout.activity_tugas_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        createNotificationChannel();
        createNotificationPermission();

        txt1_layout = findViewById(R.id.txt1_layout);
        txt2_layout = findViewById(R.id.txt2_layout);
        txt3_layout = findViewById(R.id.txt3_layout);
        txt4_layout = findViewById(R.id.txt4_layout);

        txt1 = findViewById(R.id.editText1);
        txt2 = findViewById(R.id.editText2);
        txt3 = findViewById(R.id.editText3);
        txt4 = findViewById(R.id.editText4);
        txt_upload_tugas = findViewById(R.id.txt_upload_tugas);
        progressBar = findViewById(R.id.progress_bar);
        btn_upload = findViewById(R.id.btn_upload);
        Button btn_simpan = findViewById(R.id.btn_simpan);
        Button btn_hapus = findViewById(R.id.btn_hapus);
        Button btn_download = findViewById(R.id.btn_download);
        Button btn_upload_tugas = findViewById(R.id.btn_upload_tugas);
        Button btn_tugas_siswa = findViewById(R.id.btn_tugas_siswa);
        Button btn_notifikasi = findViewById(R.id.btn_notifikasi);

        LinearLayout layout_save = findViewById(R.id.layout_save);

        if (!id.equals(""))
        {
            finalCom = "edit";
            btn_upload.setVisibility(View.GONE);
            txt_upload_tugas.setVisibility(View.GONE);
            if (user_tipe.equals("guru"))
            {
                btn_tugas_siswa.setVisibility(View.VISIBLE);
            }
            LoadData();
        } else {
            finalCom = "tambah";
            btn_hapus.setVisibility(View.GONE);
        }

        if (user_tipe.equals("siswa"))
        {
            txt_upload_tugas.setVisibility(View.GONE);
            layout_save.setVisibility(View.GONE);
            btn_upload.setVisibility(View.GONE);
            btn_download.setVisibility(View.VISIBLE);
            btn_notifikasi.setVisibility(View.VISIBLE);
            txt1.setEnabled(false);
            txt2.setEnabled(false);
            txt3.setEnabled(false);
            txt4.setEnabled(false);
        }
        else if (user_tipe.equals("guru"))
        {
            btn_download.setVisibility(View.GONE);
        }

        if (kumpul.equals("true"))
        {
            btn_upload_tugas.setVisibility(View.VISIBLE);
            btn_download.setVisibility(View.GONE);
        }

        txt3.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Calendar newCalendar = Calendar.getInstance();
                DatePickerDialog datePickerDialog = new DatePickerDialog(TugasDetail.this, new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int monthOfYear, int dayOfMonth) {
                        SimpleDateFormat dateFormatter = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                        Calendar newDate = Calendar.getInstance();
                        newDate.set(year, monthOfYear, dayOfMonth);
                        txt3.setText(dateFormatter.format(newDate.getTime()));
                    }
                },newCalendar.get(Calendar.YEAR), newCalendar.get(Calendar.MONTH), newCalendar.get(Calendar.DAY_OF_MONTH));
                datePickerDialog.show();
            }
        });

        btn_upload.setOnClickListener(click -> {
            getKeysAndProceed();
        });

        btn_download.setOnClickListener(click -> {
            checkPermissionAndProceed();
        });

        btn_upload_tugas.setOnClickListener(click -> {
            getKeysAndProceed();
        });

        btn_notifikasi.setOnClickListener(click -> {
            createNotification();
        });

        btn_tugas_siswa.setOnClickListener(click -> {
            Intent i = new Intent(TugasDetail.this, TugasSiswa.class);
            i.putExtra("id", id);
            startActivity(i);
        });

        btn_simpan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(TugasDetail.this)
                        .setTitle("Konfirmasi Simpan")
                        .setMessage("Apakah data akan di simpan?")
                        .setIcon(R.drawable.article_24px)
                        .setCancelable(false)
                        .setPositiveButton("Ya", (dialog, which) -> {
                            encryptAndUploadFile();
                        })
                        .setNegativeButton("Tidak", (dialog, which) -> {
                            dialog.dismiss();
                        }).show();
            }
        });

        btn_hapus.setOnClickListener(click -> {
            new AlertDialog.Builder(TugasDetail.this)
                    .setTitle("Konfirmasi Hapus")
                    .setMessage("Apakah data akan di hapus?")
                    .setIcon(R.drawable.article_24px)
                    .setCancelable(false)
                    .setPositiveButton("Ya", (dialog, which) -> {
                        RequestQueue queue = Volley.newRequestQueue(this);
                        String url = Config.url + "menu=tugas_detail&com=hapus&id=" + id;
                        System.out.println(url);
                        JsonObjectRequest request = new JsonObjectRequest(com.android.volley.Request.Method.GET, url, null, new com.android.volley.Response.Listener<JSONObject>() {
                            @Override
                            public void onResponse(JSONObject data) {
                                finish();
                            }
                        }, new com.android.volley.Response.ErrorListener() {
                            @Override
                            public void onErrorResponse(VolleyError error) {
                            }
                        });
                        queue.add(request);
                    })
                    .setNegativeButton("Tidak", (dialog, which) -> {
                        dialog.dismiss();
                    }).show();

        });

        if (kumpul.equals("download"))
        {
            btn_upload_tugas.setVisibility(View.GONE);
            btn_download.setVisibility(View.GONE);
            btn_download.setVisibility(View.GONE);
            txt_upload_tugas.setVisibility(View.GONE);
            layout_save.setVisibility(View.GONE);
            btn_upload.setVisibility(View.GONE);
            btn_download.setVisibility(View.VISIBLE);
            btn_tugas_siswa.setVisibility(View.GONE);
            btn_hapus.setVisibility(View.GONE);
            txt1_layout.setVisibility(View.GONE);
            txt2_layout.setVisibility(View.GONE);
            txt3_layout.setVisibility(View.GONE);
            txt4_layout.setVisibility(View.GONE);
        }
    }

    void PostData()
    {
        OkHttpClient client = new OkHttpClient();
        String url = Config.url + "menu=tugas_detail&com=" + finalCom;
        if (kumpul.equals("true"))
        {
            url = Config.url + "menu=tugas_kumpul";
        }
        if (!id.equals(""))
        {
            url = url + "&id=" + id;
        }
        RequestBody requestBody = new FormBody.Builder()
                .add("id_tugas", id)
                .add("judul", txt1.getText().toString())
                .add("mapel", txt2.getText().toString())
                .add("tanggal", txt3.getText().toString())
                .add("deskripsi",  txt4.getText().toString())
                .add("file",  encryptedFileName)
                .add("nama",  nama)
                .add("nomor",  nomor)
                .build();

        Request request = new Request.Builder()
                .url(url)
                .post(requestBody)
                .addHeader("Connection", "Keep-Alive")
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .build();
        System.out.println(requestBody);
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if(response.isSuccessful())
                {
                    finish();
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                e.printStackTrace();
            }
        });
    }

    void LoadData()
    {
        RequestQueue queue = Volley.newRequestQueue(this);
        String url = Config.url + "menu=tugas_detail&id=" + id;
        if (kumpul.equals("download"))
        {
            url = Config.url + "menu=tugas_siswa_detail&id=" + id;
        }
        System.out.println(url);
        JsonObjectRequest request = new JsonObjectRequest(com.android.volley.Request.Method.GET, url, null, new com.android.volley.Response.Listener<JSONObject>() {
            @Override
            public void onResponse(JSONObject data) {
                System.out.println(data);
                try {
                    if (!kumpul.equals("download"))
                    {
                        txt1.setText(data.getString("judul"));
                        txt2.setText(data.getString("mapel"));
                        txt3.setText(data.getString("tanggal"));
                        txt4.setText(data.getString("deskripsi"));
                    }
                    if (kumpul.equals("false"))
                    {
                        nama = data.getString("nama");
                        nomor = data.getString("nomor");
                    }
                    encryptedFileName = data.getString("file");
                    System.out.println("encryptedFileName: " + encryptedFileName);
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        }, new com.android.volley.Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
            }
        });
        queue.add(request);
    }

    void getKeysAndProceed() {
        setUiLoading(true, "Mempersiapkan kunci...");
        executor.execute(() -> {
            try {
                String publicKeyUrl = Config.SERVER_URL + "keys/publicKey.key";
                if (NetworkHelper.checkFileExists(publicKeyUrl)) {
                    handler.post(() -> setUiLoading(true, "Kunci ditemukan. Mengunduh..."));
                    File publicKeyFile = new File(getCacheDir(), "publicKey.key");
                    File privateKeyFile = new File(getCacheDir(), "privateKey.key");
                    NetworkHelper.downloadFile(publicKeyUrl, publicKeyFile);
                    NetworkHelper.downloadFile(Config.SERVER_URL + "keys/privateKey.key", privateKeyFile);
                    PublicKey publicKey = RSAHelper.loadPublicKey(publicKeyFile);
                    PrivateKey privateKey = RSAHelper.loadPrivateKey(privateKeyFile);
                    keyPair = new KeyPair(publicKey, privateKey);
                    Log.d(TAG, "Kunci yang ada berhasil di-download dan dimuat.");
                } else {
                    handler.post(() -> setUiLoading(true, "Kunci tidak ditemukan. Membuat kunci baru..."));
                    keyPair = RSAHelper.generateKeyPair();
                    File publicKeyFile = new File(getCacheDir(), "publicKey.key");
                    try (FileOutputStream fos = new FileOutputStream(publicKeyFile)) {
                        fos.write(keyPair.getPublic().getEncoded());
                    }
                    File privateKeyFile = new File(getCacheDir(), "privateKey.key");
                    try (FileOutputStream fos = new FileOutputStream(privateKeyFile)) {
                        fos.write(keyPair.getPrivate().getEncoded());
                    }
                    handler.post(() -> setUiLoading(true, "Mengupload kunci baru..."));
                    String uploadUrl = Config.SERVER_URL + "upload.php";
                    NetworkHelper.upload(uploadUrl, "key_data", publicKeyFile, "key");
                    NetworkHelper.upload(uploadUrl, "key_data", privateKeyFile, "key");
                    Log.d(TAG, "Kunci baru berhasil dibuat dan di-upload.");
                }
                handler.post(() -> {
                    setUiLoading(false, "Kunci sudah siap. Silakan pilih file.");
                    filePickerLauncher.launch(new String[]{"application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"});
                });
            } catch (Exception e) {
                Log.e(TAG, "Gagal mendapatkan kunci", e);
                handler.post(() -> setUiLoading(false, "Error saat mempersiapkan kunci: " + e.getMessage()));
            }
        });
    }

    void encryptAndUploadFile() {
        if (!id.equals("") && user_tipe.equals("guru"))
        {
            PostData();
            return;
        }
        if (fileUri == null)
        {
            return;
        }
        setUiLoading(true, "Mengenkripsi file...");
        executor.execute(() -> {
            try {
                InputStream inputStream = getContentResolver().openInputStream(fileUri);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int len;
                while((len = inputStream.read(buffer)) != -1) {
                    baos.write(buffer, 0, len);
                }
                byte[] fileData = baos.toByteArray();
                inputStream.close();
                baos.close();
                String originalFileName = getFileNameFromUri(fileUri);
                String extension = "";
                int dotIndex = originalFileName.lastIndexOf('.');
                if (dotIndex > 0) {
                    extension = originalFileName.substring(dotIndex);
                }
                String uniqueInput = originalFileName + System.currentTimeMillis();
                String md5Hash = RSAHelper.generateMd5(uniqueInput);
                String newEncryptedFileName = md5Hash + extension + ".enc";
                encryptedFileName = newEncryptedFileName;
                File encryptedFile = new File(getCacheDir(), newEncryptedFileName);
                RSAHelper.encryptFile(fileData, encryptedFile, keyPair.getPublic());
                Log.d(TAG, "File dienkripsi ke: " + encryptedFile.getName());
                handler.post(() -> setUiLoading(true, "Mengupload file terenkripsi..."));
                String uploadUrl = Config.SERVER_URL + "upload.php";
                String serverResponse = NetworkHelper.upload(uploadUrl, "encrypted_file", encryptedFile, "file");
                JSONObject jsonResponse = new JSONObject(serverResponse);
                if (jsonResponse.getBoolean("success")) {
                    String confirmedFileName = jsonResponse.getString("fileName");
                    Log.d(TAG, "Upload sukses. Nama file di server: " + confirmedFileName);
                    encryptedFileName = confirmedFileName;
                    handler.post(() -> {
                        setUiLoading(false, "Upload Sukses!");
                    });
                } else {
                    throw new Exception("Server melaporkan kegagalan: " + jsonResponse.getString("message"));
                }
                encryptedFile.delete();
                handler.post(() -> setUiLoadingLong(false, "Proses Selesai! File berhasil dienkripsi dan diupload."));
                handler.post(() -> PostData());

            } catch (Exception e) {
                Log.e(TAG, "Gagal enkripsi/upload file", e);
                handler.post(() -> setUiLoading(false, "Error saat enkripsi/upload: " + e.getMessage()));
            }
        });
    }

    String getFileNameFromUri(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) result = cursor.getString(nameIndex);
                }
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) result = result.substring(cut + 1);
        }
        return result;
    }

    void setUiLoadingLong(boolean isLoading, String statusText) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        Toast.makeText(TugasDetail.this, statusText, Toast.LENGTH_LONG).show();
    }

    void setUiLoading(boolean isLoading, String statusText) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        Toast.makeText(TugasDetail.this, statusText, Toast.LENGTH_SHORT).show();
        System.out.println(statusText);
    }

    void checkPermissionAndProceed() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            downloadAndDecrypt();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, STORAGE_PERMISSION_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Izin penyimpanan diberikan.", Toast.LENGTH_SHORT).show();
                downloadAndDecrypt();
            } else {
                Toast.makeText(this, "Izin penyimpanan ditolak! Aplikasi tidak dapat menyimpan file.", Toast.LENGTH_LONG).show();
            }
        }
    }

    void downloadAndDecrypt() {
        setUiLoading(true, "Memulai proses...");
        executor.execute(() -> {
            try {
                handler.post(() -> setUiLoading(true, "Mengunduh..."));
                File privateKeyFile = new File(getCacheDir(), "privateKey.key");
                NetworkHelper.downloadFile(Config.SERVER_URL + "keys/privateKey.key", privateKeyFile);
                File encryptedFile = new File(getCacheDir(), "encryptedFile.enc");
                String url = Config.SERVER_URL + "files/" + encryptedFileName;
                System.out.println(url);
                NetworkHelper.downloadFile(url, encryptedFile);
                handler.post(() -> setUiLoading(true, "Mendekripsi file..."));
                String decryptedFileName = encryptedFileName.replace(".enc", "");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentResolver resolver = getContentResolver();
                    ContentValues contentValues = new ContentValues();
                    contentValues.put(MediaStore.MediaColumns.DISPLAY_NAME, decryptedFileName);
                    contentValues.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
                    Uri newFileUri = resolver.insert(collection, contentValues);
                    if (newFileUri == null) {
                        throw new Exception("Gagal membuat file baru di MediaStore (Android Q+).");
                    }

                    try (OutputStream outputStream = resolver.openOutputStream(newFileUri)) {
                        PrivateKey privateKey = RSAHelper.loadPrivateKey(privateKeyFile);
                        RSAHelper.decryptFile(encryptedFile, outputStream, privateKey);
                    }

                } else {
                    File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    if (!downloadsDir.exists()) {
                        downloadsDir.mkdirs();
                    }
                    File decryptedFile = new File(downloadsDir, decryptedFileName);

                    if (decryptedFile.exists()) {
                        decryptedFile.delete();
                    }

                    try (OutputStream outputStream = new FileOutputStream(decryptedFile)) {
                        PrivateKey privateKey = RSAHelper.loadPrivateKey(privateKeyFile);
                        RSAHelper.decryptFile(encryptedFile, outputStream, privateKey);
                    }
                }

                privateKeyFile.delete();
                encryptedFile.delete();
                handler.post(() -> setUiLoadingLong(false, "Selesai! File berhasil disimpan di folder Downloads."));
                handler.post(() -> {
                    if (kumpul.equals("download"))
                    {
                        finish();
                    }
                });

            } catch (Exception e) {
                Log.e(TAG, "Gagal dalam proses dekripsi", e);
                handler.post(() -> setUiLoading(false, "Error: " + e.getMessage()));
            }
        });
    }

    private void createNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = Config.CHANNEL_ID;
            String description = Config.CHANNEL_ID;
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(Config.CHANNEL_ID, name, importance);
            channel.setDescription(description);
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private void createNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, Config.CHANNEL_ID)
                .setSmallIcon(R.drawable.logo)
                .setContentTitle(txt1.getText().toString())
                .setContentText(txt2.getText().toString())
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        notificationManager.notify(Config.NOTIFICATION_ID, builder.build());
    }

}