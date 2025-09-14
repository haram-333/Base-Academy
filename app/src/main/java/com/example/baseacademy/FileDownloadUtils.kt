package com.example.baseacademy

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import java.io.File

object FileDownloadUtils {
    
    /**
     * Download a file from a URL and save it to the device's Downloads folder
     */
    fun downloadFile(context: Context, url: String, fileName: String) {
        try {
            val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url))
            
            // Set download destination
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            
            // Set notification visibility
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            
            // Set title and description
            request.setTitle("Downloading $fileName")
            request.setDescription("Downloading file from Base Academy")
            
            // Allow mobile data and roaming
            request.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_MOBILE or DownloadManager.Request.NETWORK_WIFI)
            request.setAllowedOverRoaming(true)
            
            // Start download
            val downloadId = downloadManager.enqueue(request)
            
            Toast.makeText(context, "Download started: $fileName", Toast.LENGTH_SHORT).show()
            
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to start download: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    /**
     * Open a URL in the default browser
     */
    fun openUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to open link: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    /**
     * Get file name from URL
     */
    fun getFileNameFromUrl(url: String): String {
        return try {
            val uri = Uri.parse(url)
            val path = uri.path ?: "file"
            val fileName = path.substringAfterLast("/")
            if (fileName.isEmpty() || !fileName.contains(".")) {
                "downloaded_file_${System.currentTimeMillis()}"
            } else {
                fileName
            }
        } catch (e: Exception) {
            "downloaded_file_${System.currentTimeMillis()}"
        }
    }
    
    /**
     * Check if URL is valid
     */
    fun isValidUrl(url: String): Boolean {
        return try {
            val uri = Uri.parse(url)
            uri.scheme != null && (uri.scheme == "http" || uri.scheme == "https")
        } catch (e: Exception) {
            false
        }
    }
}
