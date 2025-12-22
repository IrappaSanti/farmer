package com.example.farmer.ui.site

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.databinding.DataBindingUtil
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.farmer.R
import com.example.farmer.databinding.FragmentSiteDetailsBinding

class SiteDetailsFragment : Fragment() {

    private lateinit var binding: FragmentSiteDetailsBinding
    private val landIdTypeList = ArrayList<String>()
    
    // TextWatcher instances to avoid recreation
    private lateinit var acresTextWatcher: android.text.TextWatcher
    private lateinit var hectaresTextWatcher: android.text.TextWatcher
    
    // Navigation argument
    private var isEditable: Boolean = true // Default to add mode
    private var siteId: Int? = null // For edit mode

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_site_details, container, false)
        binding.onClickListener = onSingleClickListener
        
        // Get siteId from arguments for edit mode
        siteId = arguments?.getInt("siteId")
        isEditable = siteId == null // If no siteId, it's add mode
        
        // Set title based on mode
        binding.title = if (isEditable) "Add New Site" else "Update Site Details"
        
        // Initialize button state
        binding.isButtonEnabled = false

        // Initialize TextWatchers
        initializeTextWatchers()
        
        loadLandIdTypes()
        
        // Setup radio button listeners and default selections
        setupRadioButtonListeners()
        
        // Setup UI based on edit mode
        setupUIForEditMode()
        
        // Setup validation listeners
        setupValidationListeners()
        
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

    }

    private val onSingleClickListener = View.OnClickListener { v ->
        when (v?.id) {
            R.id.button -> {
                if (validateSiteDetailsForm()) {
                    // Navigate to SiteFragment on successful validation
                    navigateToSiteScreen()
                }
            }
        }
    }

    private fun setupUIForEditMode() {
        if (isEditable) {
            // Add new site mode - enable all fields
            enableAllFields()
            binding.button.text = "Add Site"
        } else {
            disableFieldWithGreyStyling(binding.tieSiteName)
            disableFieldWithGreyStyling(binding.tieOwnerName)
            disableFieldWithGreyStyling(binding.etLandIdNumber)
            binding.button.text = "Update Site"
            applyGreyStylingToDisabledFields()
        }
    }
    
    private fun enableAllFields() {
        binding.tieSiteName.isEnabled = true
        binding.tieOwnerName.isEnabled = true
        binding.etLandIdNumber.isEnabled = true
        binding.spinnerLandIdType.isEnabled = true
    }
    
    private fun disableFieldWithGreyStyling(view: View) {
        view.isEnabled = false
        when (view) {
            is android.widget.EditText -> {
                view.setTextColor(resources.getColor(android.R.color.darker_gray, null))
                view.setHintTextColor(resources.getColor(android.R.color.darker_gray, null))
                view.setBackgroundColor(android.graphics.Color.parseColor("#E8E8E8"))
                view.setPadding(view.paddingLeft + 8, view.paddingTop + 4, view.paddingRight + 8, view.paddingBottom + 4)
            }
        }
    }
    
    private fun applyGreyStylingToDisabledFields() {
        disableFieldWithGreyStyling(binding.tieSiteName)
        disableFieldWithGreyStyling(binding.tieOwnerName)
        disableFieldWithGreyStyling(binding.etLandIdNumber)
        binding.spinnerLandIdType.isEnabled = false
        
        binding.tieSiteName.apply {
            isEnabled = false
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            setHintTextColor(resources.getColor(android.R.color.darker_gray, null))
            setBackgroundColor(android.graphics.Color.parseColor("#E8E8E8"))
        }
        
        binding.tieOwnerName.apply {
            isEnabled = false
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            setHintTextColor(resources.getColor(android.R.color.darker_gray, null))
            setBackgroundColor(android.graphics.Color.parseColor("#E8E8E8"))
        }
    }
    
    private fun loadLandIdTypes() {
        landIdTypeList.clear()
        landIdTypeList.add("Survey No")
        landIdTypeList.add("GAT No")
        landIdTypeList.add("Khasra No")

        val adapter = android.widget.ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, landIdTypeList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerLandIdType.adapter = adapter
        binding.spinnerLandIdType.setSelection(0)
    }
    
    private fun setupRadioButtonListeners() {
        // Set default selection to "Own"
        binding.rgOwnOrLeased.check(R.id.rbOwnBtn)
        
        // Setup ownership radio button listener
        binding.rgOwnOrLeased.setOnCheckedChangeListener { _, _ ->
            validateFormAndUpdateButton()
        }
    }
    
    private fun setupValidationListeners() {
        binding.tieSiteName.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                validateFormAndUpdateButton()
            }
        })
        
        binding.tieOwnerName.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                validateFormAndUpdateButton()
            }
        })
        
        binding.tieSiteAreaAcres.addTextChangedListener(acresTextWatcher)
        binding.tieSiteAreaHectares.addTextChangedListener(hectaresTextWatcher)
        
        // Note: rgOwnOrLeased validation is handled in setupRadioButtonListeners()

        binding.etLandIdNumber.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                validateFormAndUpdateButton()
            }
        })

        binding.spinnerLandIdType.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                validateFormAndUpdateButton()
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun validateFormAndUpdateButton() {
        val isValid = validateSiteDetailsForm()
        binding.isButtonEnabled = isValid
    }

    private fun validateSiteDetailsForm(): Boolean {
        // Check if site name is filled
        val siteName = binding.tieSiteName.text.toString().trim()
        if (siteName.isEmpty()) {
            return false
        }
        
        // Check if owner name is filled
        val ownerName = binding.tieOwnerName.text.toString().trim()
        if (ownerName.isEmpty()) {
            return false
        }
        
        // Check if ownership is selected
        val ownershipSelected = binding.rgOwnOrLeased.checkedRadioButtonId != -1
        if (!ownershipSelected) {
            return false
        }
        
        // Check if site area is filled (either acres or hectares)
        val acres = binding.tieSiteAreaAcres.text.toString().trim()
        val hectares = binding.tieSiteAreaHectares.text.toString().trim()
        if (acres.isEmpty() && hectares.isEmpty()) {
            return false
        }
        
        return true
    }
    
    /**
     * Gets the selected ownership type
     * Returns: 1 for Leased, 2 for Own, null if not selected
     */
    private fun getSelectedOwnershipType(): Int? {
        return when (binding.rgOwnOrLeased.checkedRadioButtonId) {
            R.id.rbLeasedBtn -> 1  // Leased = 1
            R.id.rbOwnBtn -> 2     // Own = 2
            else -> null
        }
    }

    private fun initializeTextWatchers() {
        acresTextWatcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                calculateHectaresFromAcres()
                validateFormAndUpdateButton()
            }
        }
        
        hectaresTextWatcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                calculateAcresFromHectares()
                validateFormAndUpdateButton()
            }
        }
    }
    
    private fun calculateHectaresFromAcres() {
        val acresText = binding.tieSiteAreaAcres.text.toString().trim()
        
        if (acresText.isNotEmpty()) {
            try {
                val acres = acresText.toDouble()
                val hectares = acres * 0.404686
                val formattedHectares = String.format("%.2f", hectares)
                
                binding.tieSiteAreaHectares.removeTextChangedListener(hectaresTextWatcher)
                binding.tieSiteAreaHectares.setText(formattedHectares)
                binding.tieSiteAreaHectares.addTextChangedListener(hectaresTextWatcher)
            } catch (e: NumberFormatException) {
                // Invalid format
            }
        } else {
            binding.tieSiteAreaHectares.removeTextChangedListener(hectaresTextWatcher)
            binding.tieSiteAreaHectares.setText("")
            binding.tieSiteAreaHectares.addTextChangedListener(hectaresTextWatcher)
        }
    }
    
    private fun calculateAcresFromHectares() {
        val hectaresText = binding.tieSiteAreaHectares.text.toString().trim()
        
        if (hectaresText.isNotEmpty()) {
            try {
                val hectares = hectaresText.toDouble()
                val acres = hectares / 0.404686
                val formattedAcres = String.format("%.2f", acres)
                
                binding.tieSiteAreaAcres.removeTextChangedListener(acresTextWatcher)
                binding.tieSiteAreaAcres.setText(formattedAcres)
                binding.tieSiteAreaAcres.addTextChangedListener(acresTextWatcher)
            } catch (e: NumberFormatException) {
                // Invalid format
            }
        } else {
            binding.tieSiteAreaAcres.removeTextChangedListener(acresTextWatcher)
            binding.tieSiteAreaAcres.setText("")
            binding.tieSiteAreaAcres.addTextChangedListener(acresTextWatcher)
        }
    }

    private fun navigateToSiteScreen() {
        findNavController().navigateUp()
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }
}


