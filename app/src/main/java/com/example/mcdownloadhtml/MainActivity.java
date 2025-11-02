package com.example.mcdownloadhtml;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.mcdownloadhtml.databinding.ActivityMainBinding;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.UnknownHostException;
import java.net.SocketTimeoutException;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private DownloadHtmlTask downloadTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize View Binding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        View view = binding.getRoot();
        setContentView(view);

        // Set click listener for download button
        binding.downloadButton.setOnClickListener(v -> downloadHTML());
    }

    private void downloadHTML() {
        String url = binding.urlEditText.getText().toString().trim();

        if (url.isEmpty()) {
            Toast.makeText(this, "Please enter a URL", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check network connectivity
        if (!isNetworkAvailable()) {
            Toast.makeText(this, "No internet connection available", Toast.LENGTH_LONG).show();
            return;
        }

        // Add http:// if not present
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        // Cancel any previous task
        if (downloadTask != null) {
            downloadTask.cancel(true);
        }

        // Start new download task
        downloadTask = new DownloadHtmlTask();
        downloadTask.execute(url);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }

    private class DownloadHtmlTask extends AsyncTask<String, Void, String> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            binding.htmlTextView.setText("Downloading...");
            binding.downloadButton.setEnabled(false);
        }

        @Override
        protected String doInBackground(String... urls) {
            HttpURLConnection connection = null;
            BufferedReader reader = null;
            
            try {
                URL url = new URL(urls[0]);
                connection = (HttpURLConnection) url.openConnection();
                
                // Set connection properties
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(15000); // Increased timeout
                connection.setReadTimeout(15000);    // Increased timeout
                connection.setInstanceFollowRedirects(true);
                
                // Set headers to mimic a real browser
                connection.setRequestProperty("User-Agent", 
                    "Mozilla/5.0 (Linux; Android 10; SM-G973F) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.120 Mobile Safari/537.36");
                connection.setRequestProperty("Accept", 
                    "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8");
                connection.setRequestProperty("Accept-Language", "en-US,en;q=0.5");
                connection.setRequestProperty("Accept-Encoding", "gzip, deflate");
                connection.setRequestProperty("Connection", "keep-alive");
                connection.setRequestProperty("Upgrade-Insecure-Requests", "1");

                // Connect and get response
                connection.connect();
                int responseCode = connection.getResponseCode();
                
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream(), "UTF-8")
                    );
                    StringBuilder htmlContent = new StringBuilder();
                    String line;

                    while ((line = reader.readLine()) != null) {
                        if (isCancelled()) {
                            break;
                        }
                        htmlContent.append(line).append("\n");
                    }

                    return htmlContent.toString();
                } else if (responseCode == HttpURLConnection.HTTP_MOVED_TEMP || 
                          responseCode == HttpURLConnection.HTTP_MOVED_PERM ||
                          responseCode == HttpURLConnection.HTTP_SEE_OTHER) {
                    String newUrl = connection.getHeaderField("Location");
                    return "Redirect to: " + newUrl + "\nPlease try the redirected URL.";
                } else {
                    return "HTTP Error " + responseCode + ": " + connection.getResponseMessage();
                }
                
            } catch (UnknownHostException e) {
                return "DNS Error: Unable to resolve hostname. Please check:\n" +
                       "1. Your internet connection\n" +
                       "2. The URL is correct\n" +
                       "3. Try using a different DNS (like 8.8.8.8)\n" +
                       "Error details: " + e.getMessage();
            } catch (SocketTimeoutException e) {
                return "Timeout Error: Connection timed out. Please check:\n" +
                       "1. Your internet connection speed\n" +
                       "2. The server might be slow or down\n" +
                       "Error details: " + e.getMessage();
            } catch (Exception e) {
                return "Network Error: " + e.getClass().getSimpleName() + "\n" +
                       "Details: " + e.getMessage() + "\n" +
                       "Please check your internet connection and try again.";
            } finally {
                // Clean up resources
                if (reader != null) {
                    try {
                        reader.close();
                    } catch (Exception e) {
                        // Ignore cleanup errors
                    }
                }
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }

        @Override
        protected void onPostExecute(String result) {
            super.onPostExecute(result);
            binding.downloadButton.setEnabled(true);

            if (result != null && !result.isEmpty()) {
                binding.htmlTextView.setText(result);
            } else {
                binding.htmlTextView.setText("Failed to download HTML");
                Toast.makeText(MainActivity.this, "Download failed",
                        Toast.LENGTH_SHORT).show();
            }
        }

        @Override
        protected void onCancelled() {
            super.onCancelled();
            binding.downloadButton.setEnabled(true);
            binding.htmlTextView.setText("Download cancelled");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (downloadTask != null && !downloadTask.isCancelled()) {
            downloadTask.cancel(true);
        }
    }
}