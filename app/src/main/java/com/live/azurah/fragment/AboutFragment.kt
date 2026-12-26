package com.live.azurah.fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isGone
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.live.azurah.activity.HomeActivity
import com.live.azurah.activity.MyBadgesActivity
import com.live.azurah.adapter.InterestAdapter
import com.live.azurah.adapter.ProfileBadgeAdapter
import com.live.azurah.adapter.PromptAdapter
import com.live.azurah.databinding.FragmentAboutBinding
import com.live.azurah.model.CountryModel
import com.live.azurah.model.InterestModel
import com.live.azurah.model.InterestResponse
import com.live.azurah.model.ProfileBadge
import com.live.azurah.model.ProfileBadgesData
import com.live.azurah.model.ProfileResponse
import com.live.azurah.model.PromptModel
import com.live.azurah.model.countryInfoList
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.util.gone
import com.live.azurah.util.visible
import com.live.azurah.viewmodel.CommonViewModel
import com.live.azurah.viewmodel.SharedViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AboutFragment(var from :Int = 0) : Fragment(),InterestAdapter.ClickListener,PromptAdapter.ClickListener {
    private lateinit var binding: FragmentAboutBinding
    private  var list  = ArrayList<InterestResponse.Body>()
    private lateinit var adapter: InterestAdapter

    private val promptList = ArrayList<PromptModel>()
    private lateinit var promptAdapter : PromptAdapter
//    private val loaderDialog by lazy { LoaderDialog(requireContext()) }
    private val viewModel by viewModels<CommonViewModel>()
    private lateinit var sharedViewModel: SharedViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentAboutBinding.inflate(inflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sharedViewModel = ViewModelProvider(requireActivity())[SharedViewModel::class.java]
        setInterestAdapter()

        binding.tvChoosePrompt.text = "Get to Know Me:"

        sharedViewModel.profile.observe(viewLifecycleOwner, Observer {
            val data = it

            if (from == 1){
                val profileType = data?.profileType ?: -1
                val isFollowByMe = data?.isFollowByMe ?: -1
                Log.d("hgcsghxxgghx",profileType.toString())
                Log.d("hgcsghxxgghx",isFollowByMe.toString())
                if (profileType != -1){
                    if (profileType == 1 && isFollowByMe != 1) {
                        binding.tvNoDataFound.visible()
                        binding.nsAllLayout.gone()
                        binding.tvNoDataFound.text = buildString {
                            append("This account is private.")
                        }
                    }else{
                        binding.nsAllLayout.visible()
                        binding.tvNoDataFound.gone()
                    }
                }else{
                    binding.nsAllLayout.visible()
                    binding.tvNoDataFound.gone()
                }
            }else{
                binding.nsAllLayout.visible()
                binding.tvNoDataFound.gone()

            }

            val pos = countryInfoList.indexOfFirst { it.name == data?.country }
            if (pos != -1){
                binding.tvCountryName.text = countryInfoList[pos].name
                binding.ivFlag.setImageResource(countryInfoList[pos].flag!!)
            }else{
                binding.viewLocation.gone()
                binding.ivFlag.gone()
                binding.tvCountryName.gone()
            }

            Log.d("asfssdgdsg",data?.country.toString())
            if (data?.country.isNullOrEmpty()){
                binding.viewLocation.gone()
                binding.ivFlag.gone()
                binding.tvCountryName.gone()
                binding.tvLocation.gone()
                binding.view1.gone()
            }else{
                binding.viewLocation.visible()
                binding.ivFlag.visible()
                binding.tvCountryName.visible()
                binding.tvLocation.visible()
                binding.view1.visible()
            }

             val interestList = data?.userInterests?.map { InterestResponse.Body(
                image = it?.interest?.image,
                name = it?.interest?.name,
                id = it?.interest?.id
            ) }
            if (interestList != null) {
                list.clear()
                list.addAll(interestList)
            }
            val prompt = data?.userAnswers?.map { PromptModel(
                description = it?.description,
                name = it?.question?.title?: "",
                question_id = it?.questionId.toString()
            ) }
            if (prompt != null) {
                promptList.clear()
                promptList.addAll(prompt)
            }
            setInterestAdapter()

            if(promptList.isEmpty()){
                binding.rvPrompts.gone()
                binding.tvChoosePrompt.gone()
                binding.view3.gone()
            }else{
                binding.rvPrompts.visible()
                binding.tvChoosePrompt.visible()
                binding.view3.visible()
            }

            setupBadgesSection(data)
        })
    }

    private fun setupBadgesSection(data: ProfileResponse.Body?) {
        val streakBadges = ProfileBadgesData.achievedStreakBadges(data?.badges)
        val leagueBadges = ProfileBadgesData.achievedLeagueBadges(data?.badges)

        binding.clBadgesSection.visible()
        binding.tvMyBadges.text = if (from == 0) "My Badges:" else "Badges:"

        val totalStreaks = data?.badges?.streaks?.totalCount ?: 6
        val totalLeagues = data?.badges?.leagues?.totalCount ?: 6
        val totalEarned = streakBadges.size + leagueBadges.size

        binding.llStreaksHeader.visible()
        if (streakBadges.isEmpty()) {
            binding.llViewAllStreaks.gone()
            binding.rvStreakBadges.gone()
            binding.tvNoStreaks.visible()
        } else {
            binding.tvNoStreaks.gone()
            binding.rvStreakBadges.visible()
            bindBadgePreviewRow(
                badges = streakBadges,
                recyclerView = binding.rvStreakBadges,
                viewAllContainer = binding.llViewAllStreaks,
                viewAllText = binding.tvViewAllStreaks,
                scrollToSection = MyBadgesActivity.SECTION_STREAKS,
                allStreakBadges = streakBadges,
                allLeagueBadges = leagueBadges,
                totalStreaks = totalStreaks,
                totalLeagues = totalLeagues,
                totalEarned = totalEarned
            )
        }

        binding.llLeaguesHeader.visible()
        if (leagueBadges.isEmpty()) {
            binding.llViewAllLeagues.gone()
            binding.rvLeagueBadges.gone()
            binding.tvNoLeagues.visible()
        } else {
            binding.tvNoLeagues.gone()
            binding.rvLeagueBadges.visible()
            bindBadgePreviewRow(
                badges = leagueBadges,
                recyclerView = binding.rvLeagueBadges,
                viewAllContainer = binding.llViewAllLeagues,
                viewAllText = binding.tvViewAllLeagues,
                scrollToSection = MyBadgesActivity.SECTION_LEAGUES,
                allStreakBadges = streakBadges,
                allLeagueBadges = leagueBadges,
                totalStreaks = totalStreaks,
                totalLeagues = totalLeagues,
                totalEarned = totalEarned
            )
        }
    }

    private fun bindBadgePreviewRow(
        badges: List<ProfileBadge>,
        recyclerView: androidx.recyclerview.widget.RecyclerView,
        viewAllContainer: View,
        viewAllText: android.widget.TextView,
        scrollToSection: String,
        allStreakBadges: ArrayList<ProfileBadge>,
        allLeagueBadges: ArrayList<ProfileBadge>,
        totalStreaks: Int,
        totalLeagues: Int,
        totalEarned: Int
    ) {
        val previewBadges = badges.asReversed().take(3)
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 3)
        recyclerView.adapter = ProfileBadgeAdapter(previewBadges)

        if (badges.size > 3) {
            viewAllContainer.visible()
            viewAllText.text = "View all (${badges.size})"
            viewAllContainer.setOnClickListener {
                val intent = Intent(requireContext(), MyBadgesActivity::class.java).apply {
                    putExtra(MyBadgesActivity.EXTRA_SCROLL_SECTION, scrollToSection)
                    putExtra(MyBadgesActivity.EXTRA_STREAK_BADGES, allStreakBadges)
                    putExtra(MyBadgesActivity.EXTRA_LEAGUE_BADGES, allLeagueBadges)
                    putExtra(MyBadgesActivity.EXTRA_TOTAL_STREAKS, totalStreaks)
                    putExtra(MyBadgesActivity.EXTRA_TOTAL_LEAGUES, totalLeagues)
                    putExtra(MyBadgesActivity.EXTRA_TOTAL_EARNED, totalEarned)
                    putExtra(MyBadgesActivity.EXTRA_IS_OTHER_USER, from != 0)
                }
                startActivity(intent)
            }
        } else {
            viewAllContainer.gone()
        }
    }

    private fun setInterestAdapter() {
        adapter = InterestAdapter(requireContext(),list,this,1)
        binding.rvInterest.adapter = adapter

        promptAdapter = PromptAdapter(requireContext(),promptList,1,this)
        binding.rvPrompts.adapter = promptAdapter
    }

    private fun replaceFragment(fragment: Fragment){
        with(requireActivity() as HomeActivity){
            requireActivity().supportFragmentManager.beginTransaction().replace(binding.fragmentContainer.id, fragment).addToBackStack(null).commit()
        }
    }

    override fun onClick() {

    }

    override fun onCLick(type: Int, view: View,pos:Int) {
    }
}