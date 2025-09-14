package com.example.baseacademy

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.google.firebase.firestore.DocumentSnapshot
import java.text.SimpleDateFormat
import java.util.*

object ModuleAssignmentViewUtils {
    
    /**
     * Create a module view with download and link functionality
     */
    fun createModuleView(
        context: Context,
        moduleDoc: DocumentSnapshot,
        onModuleClick: (String) -> Unit = {}
    ): View {
        val inflater = LayoutInflater.from(context)
        val moduleView = inflater.inflate(R.layout.item_firebase_module, null)
        
        // Get module data
        val title = moduleDoc.getString("title") ?: "Untitled Module"
        val description = moduleDoc.getString("description") ?: ""
        val externalLink = moduleDoc.getString("externalLink") ?: ""
        val attachments = moduleDoc.get("attachments") as? List<String> ?: emptyList()
        val createdAt = moduleDoc.getTimestamp("createdAt")
        val moduleNumber = moduleDoc.getLong("moduleNumber") ?: 0L
        
        // Set basic info with module number
        val displayTitle = if (moduleNumber > 0) "Module $moduleNumber: $title" else title
        moduleView.findViewById<TextView>(R.id.module_title).text = displayTitle
        moduleView.findViewById<TextView>(R.id.module_description).text = description
        
        // Set date
        val dateText = if (createdAt != null) {
            val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
            dateFormat.format(createdAt.toDate())
        } else {
            "Unknown"
        }
        moduleView.findViewById<TextView>(R.id.module_date).text = dateText
        
        // Handle external link
        val externalLinkSection = moduleView.findViewById<LinearLayout>(R.id.external_link_section)
        if (externalLink.isNotEmpty() && FileDownloadUtils.isValidUrl(externalLink)) {
            externalLinkSection.visibility = View.VISIBLE
            externalLinkSection.setOnClickListener {
                FileDownloadUtils.openUrl(context, externalLink)
            }
        } else {
            externalLinkSection.visibility = View.GONE
        }
        
        // Handle attachments
        val attachmentsSection = moduleView.findViewById<LinearLayout>(R.id.attachments_section)
        val attachmentsList = moduleView.findViewById<LinearLayout>(R.id.attachments_list)
        
        if (attachments.isNotEmpty()) {
            attachmentsSection.visibility = View.VISIBLE
            attachmentsList.removeAllViews()
            
            attachments.forEach { attachmentUrl ->
                val attachmentView = createAttachmentView(context, attachmentUrl)
                attachmentsList.addView(attachmentView)
            }
        } else {
            attachmentsSection.visibility = View.GONE
        }
        
        // Set click listener for module
        moduleView.setOnClickListener {
            onModuleClick(moduleDoc.id)
        }
        
        return moduleView
    }
    
    /**
     * Create an assignment view with download and link functionality
     */
    fun createAssignmentView(
        context: Context,
        assignmentDoc: DocumentSnapshot,
        onAssignmentClick: (String) -> Unit = {}
    ): View {
        val inflater = LayoutInflater.from(context)
        val assignmentView = inflater.inflate(R.layout.item_firebase_assignment, null)
        
        // Get assignment data
        val title = assignmentDoc.getString("title") ?: "Untitled Assignment"
        val description = assignmentDoc.getString("description") ?: ""
        val externalLink = assignmentDoc.getString("externalLink") ?: ""
        val attachments = assignmentDoc.get("attachments") as? List<String> ?: emptyList()
        val dueDate = assignmentDoc.getTimestamp("dueDate")
        
        // Set basic info
        assignmentView.findViewById<TextView>(R.id.assignment_title).text = title
        assignmentView.findViewById<TextView>(R.id.assignment_description).text = description
        
        // Set due date
        val dueDateText = if (dueDate != null) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            "Due: ${dateFormat.format(dueDate.toDate())}"
        } else {
            "Due: Unknown"
        }
        assignmentView.findViewById<TextView>(R.id.assignment_due_date).text = dueDateText
        
        // Handle external link
        val externalLinkSection = assignmentView.findViewById<LinearLayout>(R.id.external_link_section)
        if (externalLink.isNotEmpty() && FileDownloadUtils.isValidUrl(externalLink)) {
            externalLinkSection.visibility = View.VISIBLE
            externalLinkSection.setOnClickListener {
                FileDownloadUtils.openUrl(context, externalLink)
            }
        } else {
            externalLinkSection.visibility = View.GONE
        }
        
        // Handle attachments
        val attachmentsSection = assignmentView.findViewById<LinearLayout>(R.id.attachments_section)
        val attachmentsList = assignmentView.findViewById<LinearLayout>(R.id.attachments_list)
        
        if (attachments.isNotEmpty()) {
            attachmentsSection.visibility = View.VISIBLE
            attachmentsList.removeAllViews()
            
            attachments.forEach { attachmentUrl ->
                val attachmentView = createAttachmentView(context, attachmentUrl)
                attachmentsList.addView(attachmentView)
            }
        } else {
            attachmentsSection.visibility = View.GONE
        }
        
        // Set button click listeners
        assignmentView.findViewById<View>(R.id.btn_view_details).setOnClickListener {
            onAssignmentClick(assignmentDoc.id)
        }
        
        return assignmentView
    }
    
    /**
     * Create an attachment view with download functionality
     */
    private fun createAttachmentView(context: Context, attachmentUrl: String): View {
        val inflater = LayoutInflater.from(context)
        val attachmentView = inflater.inflate(R.layout.item_attachment, null)
        
        val fileName = FileDownloadUtils.getFileNameFromUrl(attachmentUrl)
        val icon = getFileIcon(fileName)
        
        attachmentView.findViewById<TextView>(R.id.attachment_name).text = fileName
        attachmentView.findViewById<ImageView>(R.id.attachment_icon).setImageResource(icon)
        
        attachmentView.setOnClickListener {
            FileDownloadUtils.downloadFile(context, attachmentUrl, fileName)
        }
        
        return attachmentView
    }
    
    /**
     * Get appropriate icon for file type
     */
    private fun getFileIcon(fileName: String): Int {
        return when {
            fileName.endsWith(".pdf", true) -> R.drawable.ic_pdf
            fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) -> R.drawable.ic_doc
            fileName.endsWith(".txt", true) -> R.drawable.ic_file
            fileName.endsWith(".jpg", true) || fileName.endsWith(".png", true) -> R.drawable.ic_image
            fileName.endsWith(".mp4", true) || fileName.endsWith(".avi", true) -> R.drawable.ic_video
            fileName.endsWith(".mp3", true) || fileName.endsWith(".wav", true) -> R.drawable.ic_audio
            else -> R.drawable.ic_file
        }
    }
}
