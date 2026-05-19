package com.example.goalconnect

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class FixturesFragment : Fragment() {

    private lateinit var rv: RecyclerView
    private lateinit var tvEmptyFixtures: TextView
    private lateinit var adapter: MatchesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_fixtures, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rv = view.findViewById(R.id.rvFixtures)
        tvEmptyFixtures = view.findViewById(R.id.tvEmptyFixtures)

        rv.layoutManager = LinearLayoutManager(requireContext())

        loadFixtures()
    }

    override fun onResume() {
        super.onResume()
        loadFixtures()
    }

    private fun loadFixtures() {
        val email = UserProfileRepository.email.trim().lowercase()
        val fullName = UserProfileRepository.fullName.trim().lowercase()

        val matches = MatchesRepository.allMatches.filter { match ->
            match.teamPlayers.any { team ->
                team.any { player ->
                    val p = player.trim().lowercase()

                    val foundByEmail = email.isNotEmpty() && p.contains(email)
                    val foundByName = fullName.isNotEmpty() && p.contains(fullName)

                    foundByEmail || foundByName
                }
            }
        }.toMutableList()

        if (matches.isEmpty()) {
            rv.visibility = View.GONE
            tvEmptyFixtures.visibility = View.VISIBLE
        } else {
            rv.visibility = View.VISIBLE
            tvEmptyFixtures.visibility = View.GONE

            adapter = MatchesAdapter(
                items = matches,
                showJoinButton = false,
                onOpenDetails = { match ->
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, CardDetailsFragment.newInstance(match))
                        .addToBackStack(null)
                        .commit()
                }
            )

            rv.adapter = adapter
        }
    }
}