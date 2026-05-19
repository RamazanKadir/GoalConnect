package com.example.goalconnect

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration

class HomeFragment : Fragment() {

    private var rvMatches: RecyclerView? = null
    private var matchesListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvMorning = view.findViewById<TextView>(R.id.tvMorning)
        val tvName = view.findViewById<TextView>(R.id.tvName)

        if (UserProfileRepository.isAccountCreated && UserProfileRepository.fullName.isNotEmpty()) {
            tvMorning.text = "Welcome,"
            tvName.text = UserProfileRepository.fullName
        } else {
            tvMorning.text = ""
            tvName.text = ""
        }

        rvMatches = view.findViewById(R.id.rvMatches)
        rvMatches?.layoutManager = LinearLayoutManager(requireContext())

        setupMatchesList()
        startMatchesListener()

        val ivMessages = view.findViewById<ImageView>(R.id.ivMessages)
        val ivMenu = view.findViewById<ImageView>(R.id.ivMenu)

        ivMessages.setOnClickListener {
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, MessagesFragment())
                .addToBackStack(null)
                .commit()
        }

        ivMenu.setOnClickListener {
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CreateMatchFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        matchesListener?.remove()
        matchesListener = null
        rvMatches = null
    }

    private fun startMatchesListener() {
        matchesListener?.remove()

        matchesListener = MatchesRepository.listenMatchesFromFirestore(
            onChanged = {
                if (isAdded) {
                    setupMatchesList()
                }
            },
            onFailure = { exception ->
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Firestore live sync қатесі: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun setupMatchesList() {
        rvMatches?.adapter = MatchesAdapter(
            items = MatchesRepository.allMatches,
            showJoinButton = true,
            onOpenDetails = { match ->
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, CardDetailsFragment.newInstance(match))
                    .addToBackStack(null)
                    .commit()
            }
        )
    }
}