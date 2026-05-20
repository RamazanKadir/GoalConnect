package com.example.goalconnect

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CreateMatchFragment : Fragment() {

    private var selectedYear = -1
    private var selectedMonth = -1
    private var selectedDay = -1

    private var startHour = -1
    private var startMinute = -1

    private var endHour = -1
    private var endMinute = -1

    private var isCreating = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_create_match, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etTitle = view.findViewById<EditText>(R.id.etTitle)
        val etLocation = view.findViewById<EditText>(R.id.etLocation)
        val etDescription = view.findViewById<EditText>(R.id.etDescription)
        val etDate = view.findViewById<EditText>(R.id.etDate)
        val etTime = view.findViewById<EditText>(R.id.etTime)
        val etEndTime = view.findViewById<EditText>(R.id.etEndTime)
        val etPlayers = view.findViewById<EditText>(R.id.etPlayers)
        val etTeams = view.findViewById<EditText>(R.id.etTeams)
        val etPrice = view.findViewById<EditText>(R.id.etPrice)

        val rgPlay = view.findViewById<RadioGroup>(R.id.rgPlay)
        val btnCreate = view.findViewById<View>(R.id.btnCreate)
        val ivBack = view.findViewById<ImageView>(R.id.ivBack)

        ivBack.setOnClickListener {
            requireActivity().supportFragmentManager.popBackStack()
        }

        etDate.setOnClickListener {
            val cal = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, y, m, d ->
                selectedYear = y
                selectedMonth = m
                selectedDay = d

                val sdf = SimpleDateFormat("EEE, d MMM", Locale("kk"))
                val c = Calendar.getInstance()
                c.set(y, m, d)
                etDate.setText(sdf.format(c.time))
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }

        etTime.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(requireContext(), { _, h, m ->
                startHour = h
                startMinute = m
                etTime.setText(String.format("%02d:%02d", h, m))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        etEndTime.setOnClickListener {
            val cal = Calendar.getInstance()
            TimePickerDialog(requireContext(), { _, h, m ->
                endHour = h
                endMinute = m
                etEndTime.setText(String.format("%02d:%02d", h, m))
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }

        btnCreate.setOnClickListener {
            if (isCreating) return@setOnClickListener

            if (!isInternetAvailable()) {
                Toast.makeText(requireContext(), "Интернет жоқ", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val title = etTitle.text.toString().trim()
            val location = etLocation.text.toString().trim()
            val description = etDescription.text.toString().trim()
            val date = etDate.text.toString().trim()
            val priceText = etPrice.text.toString().trim()
            val playersText = etPlayers.text.toString().trim()
            val teamsText = etTeams.text.toString().trim()

            if (title.isEmpty() || location.isEmpty() || date.isEmpty()
                || priceText.isEmpty() || playersText.isEmpty() || teamsText.isEmpty()
            ) {
                Toast.makeText(requireContext(), "Барлық міндетті өрістерді толтырыңыз", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (startHour == -1 || endHour == -1) {
                Toast.makeText(requireContext(), "Басталу және аяқталу уақытын таңдаңыз", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val maxPlayers = playersText.toIntOrNull()
            val teamCount = teamsText.toIntOrNull()
            val price = priceText.toIntOrNull()

            if (maxPlayers == null || maxPlayers <= 0 || teamCount == null || teamCount < 2 || price == null || price < 0) {
                Toast.makeText(requireContext(), "Мәліметтерді дұрыс енгізіңіз", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedId = rgPlay.checkedRadioButtonId
            if (selectedId == -1) {
                Toast.makeText(requireContext(), "Сіз ойнайсыз ба, таңдаңыз", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            isCreating = true
            btnCreate.isEnabled = false

            val willPlay = selectedId == R.id.rbYes

            val timeRange = String.format(
                "%02d:%02d - %02d:%02d",
                startHour, startMinute, endHour, endMinute
            )

            val calendar = Calendar.getInstance()
            calendar.set(selectedYear, selectedMonth, selectedDay, startHour, startMinute, 0)
            calendar.set(Calendar.MILLISECOND, 0)

            val teams = MutableList(teamCount) { mutableListOf<String>() }

            if (willPlay) {
                val adminName = if (UserProfileRepository.fullName.isNotEmpty()) {
                    UserProfileRepository.fullName
                } else {
                    "Admin"
                }

                val adminAccount = if (UserProfileRepository.email.isNotEmpty()) {
                    UserProfileRepository.email
                } else {
                    "@admin"
                }

                teams[0].add("$adminName $adminAccount")
            }

            val newMatch = Match(
                time = timeRange,
                dateChip = date,
                price = "$price KZT",
                location = "📍 $location",
                format = title,
                currentPlayers = if (willPlay) 1 else 0,
                maxPlayers = maxPlayers,
                sortTimestamp = calendar.timeInMillis,
                teamCount = teamCount,
                teamPlayers = teams,
                description = description
            )

            MatchesRepository.saveMatchToFirestore(
                match = newMatch,
                onSuccess = {
                    MatchesRepository.addMatch(newMatch)

                    Toast.makeText(requireContext(), "Ойын құрылды", Toast.LENGTH_SHORT).show()

                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, HomeFragment())
                        .commit()
                },
                onFailure = { exception ->
                    isCreating = false
                    btnCreate.isEnabled = true

                    Toast.makeText(
                        requireContext(),
                        "Firestore қатесі: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            )
        }
    }

    private fun isInternetAvailable(): Boolean {
        val connectivityManager =
            requireContext().getSystemService(ConnectivityManager::class.java)

        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}