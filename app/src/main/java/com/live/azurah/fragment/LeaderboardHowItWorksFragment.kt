package com.live.azurah.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.live.azurah.databinding.FragmentLeaderboardHowItWorksBinding

class LeaderboardHowItWorksFragment : Fragment() {
    private var _binding: FragmentLeaderboardHowItWorksBinding? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLeaderboardHowItWorksBinding.inflate(inflater, container, false)
        return _binding!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = _binding ?: return
        binding.tvRuleOne.text =
            "Following ranks you among people you follow or who follow you. Top 10 always pinned, then you see the 5 people directly above and below your position."
        binding.tvRuleTwo.text =
            "Top 100 shows the highest scorers across all of AZRIUS. If you are in the Top 100, you will see your position highlighted."
        binding.tvRuleThree.text =
            "Scores reset on the 1st of every month. Your badge is permanent and never resets."
        binding.tvRuleFour.text =
            "The quiz is Premium only. Complete your Devotional + Prayer first each day to unlock it."
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
