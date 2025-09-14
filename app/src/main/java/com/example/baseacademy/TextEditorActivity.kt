package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class TextEditorActivity : AppCompatActivity() {
    
    private lateinit var btnBack: ImageButton
    private lateinit var headerTitle: TextView
    private lateinit var btnSave: Button
    private lateinit var fieldLabel: TextView
    private lateinit var textInput: EditText
    private lateinit var characterCount: TextView
    
    private var fieldType: String = ""
    private var currentText: String = ""
    private var maxLength: Int = 1000
    
    companion object {
        const val EXTRA_FIELD_TYPE = "field_type"
        const val EXTRA_CURRENT_TEXT = "current_text"
        const val EXTRA_FIELD_LABEL = "field_label"
        const val EXTRA_MAX_LENGTH = "max_length"
        const val RESULT_TEXT = "result_text"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_text_editor)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        initializeViews()
        setupClickListeners()
        loadIntentData()
        setupTextWatcher()
    }
    
    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        headerTitle = findViewById(R.id.headerTitle)
        btnSave = findViewById(R.id.btnSave)
        fieldLabel = findViewById(R.id.fieldLabel)
        textInput = findViewById(R.id.textInput)
        characterCount = findViewById(R.id.characterCount)
    }
    
    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }
        
        btnSave.setOnClickListener {
            val resultText = textInput.text.toString().trim()
            val resultIntent = Intent()
            resultIntent.putExtra(RESULT_TEXT, resultText)
            resultIntent.putExtra(EXTRA_FIELD_TYPE, fieldType)
            
            // Debug logging
            android.util.Log.d("TextEditorActivity", "Saving result: fieldType=$fieldType, text='$resultText'")
            
            setResult(RESULT_OK, resultIntent)
            finish()
        }
    }
    
    private fun loadIntentData() {
        fieldType = intent.getStringExtra(EXTRA_FIELD_TYPE) ?: ""
        currentText = intent.getStringExtra(EXTRA_CURRENT_TEXT) ?: ""
        val fieldLabelText = intent.getStringExtra(EXTRA_FIELD_LABEL) ?: "Edit Text"
        maxLength = intent.getIntExtra(EXTRA_MAX_LENGTH, 1000)
        
        // Set field label and header title
        fieldLabel.text = fieldLabelText
        headerTitle.text = fieldLabelText
        
        // Set current text
        textInput.setText(currentText)
        
        // Set cursor to end
        textInput.setSelection(textInput.text.length)
        
        // Set max length
        textInput.filters = arrayOf(android.text.InputFilter.LengthFilter(maxLength))
        
        // Update character count
        updateCharacterCount()
    }
    
    private fun setupTextWatcher() {
        textInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateCharacterCount()
            }
            
            override fun afterTextChanged(s: Editable?) {}
        })
    }
    
    private fun updateCharacterCount() {
        val currentLength = textInput.text.length
        characterCount.text = "$currentLength / $maxLength characters"
        
        // Change color based on length
        if (currentLength > maxLength * 0.9) {
            characterCount.setTextColor(resources.getColor(android.R.color.holo_red_dark, null))
        } else if (currentLength > maxLength * 0.7) {
            characterCount.setTextColor(resources.getColor(android.R.color.holo_orange_dark, null))
        } else {
            characterCount.setTextColor(resources.getColor(android.R.color.darker_gray, null))
        }
    }
    
    override fun onBackPressed() {
        // Check if text has changed
        val newText = textInput.text.toString().trim()
        if (newText != currentText) {
            // Show confirmation dialog
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Discard Changes?")
                .setMessage("You have unsaved changes. Are you sure you want to go back?")
                .setPositiveButton("Discard") { _, _ ->
                    super.onBackPressed()
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else {
            super.onBackPressed()
        }
    }
}
