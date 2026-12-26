package com.live.azurah.activity

import android.app.AlertDialog
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.live.azurah.R
import com.live.azurah.adapter.ViewPagerAdapter
import com.live.azurah.databinding.ActivityHomeBinding
import com.live.azurah.databinding.DialogShareBinding
import com.live.azurah.databinding.FaithBuilderDialogBinding
import com.live.azurah.databinding.MenuReportBinding
import com.live.azurah.databinding.SureDialogBinding
import com.live.azurah.fragment.AllShopCategoryFragment
import com.live.azurah.fragment.BibleFragment
import com.live.azurah.fragment.CategoryDetailFragment
import com.live.azurah.fragment.DashBoardFragment
import com.live.azurah.fragment.EventFragment
import com.live.azurah.fragment.FavouriteFragment
import com.live.azurah.fragment.FollowFollowingFragment
import com.live.azurah.fragment.HomeFragment
import com.live.azurah.fragment.HomeIntroFragment
import com.live.azurah.fragment.ProfileFragment
import com.live.azurah.fragment.SearchHomeFragment
import com.live.azurah.fragment.SearchProductFragment
import com.live.azurah.fragment.ShopFragment
import com.live.azurah.fragment.SongFragment
import com.live.azurah.fragment.SuggetionForYouFragment
import com.live.azurah.fragment.UserLikesFragment
import com.live.azurah.model.CommonResponse
import com.live.azurah.model.CommunityForumResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Status
import com.live.azurah.util.getPreference
import com.live.azurah.util.gone
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.util.visible
import com.live.azurah.viewmodel.SharedViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeActivity : AppCompatActivity() {
    private lateinit var sharedViewModel: SharedViewModel

    lateinit var binding : ActivityHomeBinding
    private var updateDialog: Dialog? = null
    private lateinit var fragmentList: MutableList<Fragment>
    private lateinit var viewpagerAdapter: ViewPagerAdapter
    private var searchType = 0
    private var notificationCount = 0
    private var favouriteCount = 0
    private var eventCount = 0
    private var messageCount = 0
    private var currentPos = 0
    private var from = ""
    private var backPressedTime: Long = 0
    private val doubleBackToExitDuration: Long = 2000


    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Save the current tab position and search type
        outState.putInt("SAVED_TAB_POS", currentPos)
        outState.putInt("SAVED_SEARCH_TYPE", searchType)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.updatePadding(
                left = systemBars.left,
                bottom = 0,
                right = systemBars.right,
                top = systemBars.top
            )
            binding.flBottomNavWrapper.updatePadding(
                bottom = systemBars.bottom
            )
            insets
        }
        sharedViewModel = ViewModelProvider(this)[SharedViewModel::class.java]
        from = intent.getStringExtra("from") ?: ""
        initData()
        initFragment()
        binding.viewPager.isUserInputEnabled = false

        if (savedInstanceState != null) {
            // Restore saved values from the bundle
            currentPos = savedInstanceState.getInt("SAVED_TAB_POS", 0)
            searchType = savedInstanceState.getInt("SAVED_SEARCH_TYPE", 0)

            // ViewPager2 usually restores its own index, but we force it for safety
            binding.viewPager.setCurrentItem(currentPos, false)

            // IMPORTANT: Highlight the correct icon in the Bottom Nav
            restoreTabUI(currentPos)
        } else {
            // FIRST TIME OPENING (Not a restoration)
            from = intent.getStringExtra("from") ?: ""
            if (from == "1") {
                window.statusBarColor = getColor(R.color.black_translucent)
                window.navigationBarColor = getColor(R.color.black_translucent)
                replaceIntroFragment(HomeIntroFragment())
            } else {
                window.statusBarColor = getColor(R.color.white)
                window.navigationBarColor = getColor(R.color.white)
            }

            // Set default tab to Home
            setTabBackgroundView(binding.ivHome, binding.tvHome, R.drawable.ic_bottom_nav_home_selected)
            searchType = 0
            binding.viewPager.setCurrentItem(0,false)
            currentPos = 0

//            showHideHomeIcon(0)
        }
        showHideHomeIcon(currentPos)
        initListener()

    }

    private fun restoreTabUI(position: Int) {
        when(position) {
            0 -> setTabBackgroundView(binding.ivHome, binding.tvHome, R.drawable.ic_bottom_nav_home_selected)
            1 -> setTabBackgroundView(binding.ivDash, binding.tvDash, R.drawable.ic_bottom_nav_dash_selected)
            2 -> setTabBackgroundView(binding.ivEvents, binding.tvEvents, R.drawable.ic_bottom_nav_bible_selected)
            3 -> setTabBackgroundView(binding.ivShop, binding.tvShop, R.drawable.ic_bottom_nav_events_selected)
            4 -> setTabBackgroundView(binding.ivProfile, binding.tvProfile, R.drawable.ic_bottom_nav_profile_selected)
            8 -> {
                setTabBackgroundView(binding.ivDash, binding.tvDash, R.drawable.ic_bottom_nav_dash_selected)
            }
        }
    }

/*
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
              val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            view.updatePadding(
                left = systemBars.left,
                bottom = systemBars.bottom,
                right = systemBars.right,
                top = systemBars.top
            )
            insets
        }
        sharedViewModel = ViewModelProvider(this)[SharedViewModel::class.java]
       from = intent.getStringExtra("from") ?: ""
        if (from == "1"){
            window.statusBarColor = getColor(R.color.black_translucent)
            window.navigationBarColor = getColor(R.color.black_translucent)
            replaceIntroFragment(HomeIntroFragment())
        }else{
            window.statusBarColor = getColor(R.color.white)
            window.navigationBarColor = getColor(R.color.white)
        }
        binding.viewPager.isUserInputEnabled = false
        showHideHomeIcon(0)
        initListener()
        initData()
        initFragment()
    }
*/

    private fun initListener() {
        binding.apply {

            sharedViewModel.count.observe(this@HomeActivity){
                it?.let {
                    favouriteCount = it.favouriteProductsCount ?: 0
                    eventCount = it.eventBookmarksCount ?: 0
                    notificationCount = it.notificationUnreadCount ?: 0

                    if (eventCount > 99){
                        ivBookmarkCount.text = "99+"
                    }else{
                        ivBookmarkCount.text = eventCount.toString()
                    }

                    if (favouriteCount > 99){
                        ivFavCount.text = "99+"
                    }else{
                        ivFavCount.text = favouriteCount.toString()
                    }

                    if (notificationCount > 99){
                        ivNotificationCount.text = "99+"
                    }else{
                        ivNotificationCount.text = notificationCount.toString()
                    }
                    updateToolbarState()
                }
            }

            /*sharedViewModel.getPostData.observe(this@HomeActivity, Observer {
                it?.let {
                    notificationCount = it.unreadNotificationCount ?: 0
                    messageCount = it.unreadMessageCount ?: 0

                    binding.ivNotificationCount.text = if (notificationCount > 99) "99+" else notificationCount.toString()
                    binding.ivChatCount.text = if (messageCount > 99) "99+" else messageCount.toString()
                    if (notificationCount > 0){
                        binding.ivNotificationCount.visible()
                    }else{
                        binding.ivNotificationCount.gone()

                    }
                    if (messageCount > 0){
                        binding.ivChatCount.visible()
                    }else{
                        binding.ivChatCount.gone()

                    }
                }
            })*/

            sharedViewModel.getPostData.observe(this@HomeActivity, Observer {
                it?.let {
                    notificationCount = it.unreadNotificationCount ?: 0
                    messageCount = it.unreadMessageCount ?: 0

                    binding.ivNotificationCount.text = if (notificationCount > 99) "99+" else notificationCount.toString()
                    binding.ivChatCount.text = if (messageCount > 99) "99+" else messageCount.toString()
                    /* if (notificationCount > 0){
                         binding.ivNotificationCount.visible()
                     }else{
                         binding.ivNotificationCount.gone()

                     }
                     if (messageCount > 0){
                         binding.ivChatCount.visible()
                     }else{
                         binding.ivChatCount.gone()

                     }*/

                    val currentTab = binding.viewPager.currentItem
                    if (currentTab == 0 || currentTab == 1) {
                        if (notificationCount > 0) binding.ivNotificationCount.visible() else binding.ivNotificationCount.gone()
                        if (messageCount > 0) binding.ivChatCount.visible() else binding.ivChatCount.gone()
                    } else {
                        // Force them GONE if we are on Favorites or any other tab
                        binding.ivNotificationCount.gone()
                        binding.ivChatCount.gone()
                    }
                }
            })

            supportFragmentManager.addOnBackStackChangedListener {
                val containerFragment = supportFragmentManager.findFragmentById(binding.fragmentContainer.id)
                if (supportFragmentManager.backStackEntryCount == 0 || containerFragment == null) {
                    val currentItem = binding.viewPager.currentItem
                    showHideHomeIcon(currentItem)
                    val homeFragment = (binding.viewPager.adapter as ViewPagerAdapter).getFragment(currentItem)
                    lifecycleScope.launch(Dispatchers.Main){
                        if (homeFragment is HomeFragment) {
                            Log.d("sdgsfgsfg", "fragmentContainer is empty and HomeFragment is visible ΓÇö resuming video")
                            homeFragment.resumeVideo()
                        }
                    }
                } else {
                    when (containerFragment) {
                        is ShopFragment -> showHideHomeIcon(5)
                        is SearchProductFragment -> showHideHomeIcon(6)
                        is FavouriteFragment -> showHideHomeIcon(8)
                        is ShopDetailFragment, is CategoryDetailFragment, is AllShopCategoryFragment, is UserLikesFragment, is SuggetionForYouFragment, is SearchHomeFragment -> showHideHomeIcon(9)
                    }
                }
            }

           val backPressedCallback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val currentFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
                    val currentShortFragment = supportFragmentManager.findFragmentById(R.id.fragmentContainerShort)
                    if (currentFragment != null){
                        when(currentFragment){
                            is SuggetionForYouFragment, is UserLikesFragment,is CategoryDetailFragment,is SongFragment,is ShopFragment,is ShopDetailFragment,is FavouriteFragment,is SearchHomeFragment,is SearchProductFragment,is AllShopCategoryFragment->{
                               Log.d("sffdfds","dfdsbfdsbdbsg")
                                LocalBroadcastManager.getInstance(this@HomeActivity).sendBroadcast(
                                    Intent("Shop")
                                )
                                supportFragmentManager.popBackStack()
                            }
                        }
                    }else if (currentShortFragment != null){
                        when(currentShortFragment){
                            is FollowFollowingFragment->{
                                supportFragmentManager.popBackStack()
                            }
                        }
                    }else{

                        when ((viewPager.adapter as ViewPagerAdapter).getFragment(viewPager.currentItem)) {
                            is ShopFragment, is FavouriteFragment, is SearchProductFragment, is ShopDetailFragment -> {
                                Log.d("sffdfds","dfdsbfdsbdbsg")
                                LocalBroadcastManager.getInstance(this@HomeActivity).sendBroadcast(Intent("Shop"))
                                setTabBackgroundView(ivDash, tvDash, R.drawable.ic_bottom_nav_dash_selected)
                                searchType = 1
                                showHideHomeIcon(1)
                                binding.viewPager.setCurrentItem(1, false)
                            }else->{
                            val currentTime = System.currentTimeMillis()
                            if (currentTime - backPressedTime < doubleBackToExitDuration) {
                                finishAffinity()
                                return
                            }
                            backPressedTime = currentTime
                            lifecycleScope.launch {
                                binding.clTapAgain.visibility = View.VISIBLE
                                delay(2000)
                                binding.clTapAgain.visibility = View.GONE
                            }
                            }
                        }
                    }
                }
            }

            onBackPressedDispatcher.addCallback(this@HomeActivity, backPressedCallback)
//            setTabBackgroundView(ivHome,tvHome,R.drawable.ic_bottom_nav_home_selected)
//            searchType = 0
//            binding.viewPager.setCurrentItem(0,false)
//            showHideHomeIcon(0)

            ivNotification.setOnClickListener {
                startActivity(Intent(this@HomeActivity,NotificationActivity::class.java))
            }

            ivMore.setOnClickListener {
                setPopUpWindow(it)
            }

            ivSearch.setOnClickListener {
                when(searchType){
                    0->{
                        replaceFragment(SearchHomeFragment())
                    }
                    1->{
                        replaceFragment(SearchHomeFragment())
                    }
                    2->{
                        startActivity(Intent(this@HomeActivity,BookmarkEventActivity::class.java))
                    }
                }
            }

            ivChat.setOnClickListener {
                startActivity(Intent(this@HomeActivity,MessageActivity::class.java))
            }

            ivBookmark.setOnClickListener {
                if (currentPos == 4){
                    startActivity(Intent(this@HomeActivity,BookmarkActivity::class.java))
                }else{
                    startActivity(Intent(this@HomeActivity,BookmarkSavedEventActivity::class.java))
                }
            }
            ivHeart.setOnClickListener {
                replaceFragment(FavouriteFragment())
            }

            ivSetting.setOnClickListener {
                startActivity(Intent(this@HomeActivity,SettingActivity::class.java))
            }

            ivShare.setOnClickListener {
                val userName = getPreference("username","")

                val shareLink = buildString {
                    append("$userName invited you to join Azrius! Download the app today to join a supportive Christian community.\n")
                    append("https://app.azrius.co.uk/common_api/deepLinking/user?user_id=${getPreference("id","")}")

                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareLink)
                }

                startActivity(Intent.createChooser(intent, "Share Post"))

//                showShareDialog()
            }

            backIcon.setOnClickListener {
                if (supportFragmentManager.backStackEntryCount > 0) {
                    onBackPressedDispatcher.onBackPressed()
                } else if (viewPager.currentItem == 5) {
                    setTabBackgroundView(ivDash, tvDash, R.drawable.ic_bottom_nav_dash_selected)
                    searchType = 1
                    showHideHomeIcon(1)
                    viewPager.setCurrentItem(1, false)
                } else if (viewPager.currentItem == 6 || viewPager.currentItem == 7 || viewPager.currentItem == 8){
                    viewPager.setCurrentItem(5, false)
                }
            }

            viewPager.registerOnPageChangeCallback(object : OnPageChangeCallback() {
                override fun onPageScrolled(
                    position: Int,
                    positionOffset: Float,
                    positionOffsetPixels: Int
                ) {
                    super.onPageScrolled(position, positionOffset, positionOffsetPixels)
                }

                override fun onPageSelected(position: Int) {
                    super.onPageSelected(position)
                    currentPos= position
                    showHideHomeIcon(position)
                }

                override fun onPageScrollStateChanged(state: Int) {
                    super.onPageScrollStateChanged(state)
                }
            })

            llHome.setOnClickListener {
                removeFragment()
                setTabBackgroundView(ivHome,tvHome,R.drawable.ic_bottom_nav_home_selected)
                searchType = 0
                binding.viewPager.setCurrentItem(0,false)
                showHideHomeIcon(0)
            }

            llDash.setOnClickListener {
                removeFragment()
                setTabBackgroundView(ivDash,tvDash,R.drawable.ic_bottom_nav_dash_selected)
                searchType = 1
                showHideHomeIcon(1)
                binding.viewPager.setCurrentItem(1,false)

            }

            llEvent.setOnClickListener {
                removeFragment()
                setTabBackgroundView(ivEvents,tvEvents,R.drawable.ic_bottom_nav_bible_selected)
                searchType = 2
                showHideHomeIcon(2)
                binding.viewPager.setCurrentItem(2,false)
            }

            llShop.setOnClickListener {
                removeFragment()
                setTabBackgroundView(ivShop,tvShop,R.drawable.ic_bottom_nav_events_selected)
                searchType = 3
                showHideHomeIcon(3)
                binding.viewPager.setCurrentItem(3,false)

            }

            llProfile.setOnClickListener {
                removeFragment()
                setTabBackgroundView(ivProfile,tvProfile,R.drawable.ic_bottom_nav_profile_selected)
                showHideHomeIcon(4)
                binding.viewPager.setCurrentItem(4,false)
            }
        }
    }

    private fun initData() {
        fragmentList = ArrayList()
        fragmentList.add(HomeFragment())
        fragmentList.add(DashBoardFragment())
        fragmentList.add(BibleFragment())
        fragmentList.add(EventFragment())
        fragmentList.add(ProfileFragment())
        fragmentList.add(ShopFragment())
        fragmentList.add(SearchProductFragment())
        fragmentList.add(ShopDetailFragment())
        fragmentList.add(FavouriteFragment())
    }

    private fun initFragment() {
        viewpagerAdapter = ViewPagerAdapter(fragmentList, this)
        binding.viewPager.adapter = viewpagerAdapter
    }

    private fun showHideHomeIcon(type:Int){
        with(binding){
            toolbar.visibility = if (type == 9 || type == 2) View.GONE else View.VISIBLE
            view.visibility = if (type == 9) View.GONE else View.VISIBLE
            applyDashboardToolbarStyle(type)
            when(type){
                0->{
                    ivNotification.visibility = View.VISIBLE
                    ivChat.visibility = View.VISIBLE
                    ivSearch.visibility = View.VISIBLE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivHeart.visibility = View.GONE
                    ivFavCount.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivMore.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    tvCenterTitle.visibility = View.GONE
                    backIcon.visibility = View.GONE
                    tvTitle.visibility = View.VISIBLE
                    bottomNav.visibility = View.VISIBLE
                    removeShortFragment()

                  /*  binding.ivNotificationCount.visible()
                    binding.ivChatCount.visible()*/
                    if (notificationCount > 0){
                        binding.ivNotificationCount.visible()
                    }else{
                        binding.ivNotificationCount.gone()
                    }
                    if (messageCount > 0){
                        binding.ivChatCount.visible()
                    }else{
                        binding.ivChatCount.gone()

                    }
                }
                1->{
                    ivNotification.visibility = View.VISIBLE
                    ivChat.visibility = View.VISIBLE
                    ivSearch.visibility = View.VISIBLE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivHeart.visibility = View.GONE
                    ivFavCount.visibility = View.GONE
                    ivMore.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    tvCenterTitle.visibility = View.GONE
                    backIcon.visibility = View.GONE
                    tvTitle.visibility = View.VISIBLE
                    bottomNav.visibility = View.VISIBLE
                    removeShortFragment()

               /*     binding.ivNotificationCount.visible()
                    binding.ivChatCount.visible()*/

                    if (notificationCount > 0){
                        binding.ivNotificationCount.visible()
                    }else{
                        binding.ivNotificationCount.gone()
                    }
                    if (messageCount > 0){
                        binding.ivChatCount.visible()
                    }else{
                        binding.ivChatCount.gone()
                    }
                }
                2->{
                    ivNotification.visibility = View.GONE
                    ivNotificationCount.visibility = View.GONE
                    ivChat.visibility = View.GONE
                    ivChatCount.visibility = View.GONE
                    ivSearch.visibility = View.GONE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivHeart.visibility = View.GONE
                    ivMore.visibility = View.GONE
                    ivFavCount.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    tvCenterTitle.visibility = View.VISIBLE
                    tvCenterTitle.text = "AZRIUS"
                    backIcon.visibility = View.GONE
                    tvTitle.visibility = View.GONE
                    bottomNav.visibility = View.VISIBLE
                    removeShortFragment()
                }
                3->{
                    ivNotification.visibility = View.GONE
                    ivNotificationCount.visibility = View.GONE
                    ivChat.visibility = View.GONE
                    ivChatCount.visibility = View.GONE
                    ivSearch.visibility = View.GONE
                    ivBookmark.visibility = View.VISIBLE
                    ivHeart.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    ivMore.visibility = View.GONE
                    ivFavCount.visibility = View.GONE
                    tvCenterTitle.visibility = View.GONE
                    backIcon.visibility = View.GONE
                    tvTitle.visibility = View.VISIBLE
                    bottomNav.visibility = View.VISIBLE

                    if (eventCount > 0){
                        binding.ivBookmarkCount.text = if (eventCount > 99) "99+" else eventCount.toString()
                        binding.ivBookmarkCount.visible()
                    }else{
                        binding.ivBookmarkCount.gone()
                    }
                    removeShortFragment()

                }
                4->{
                    ivNotification.visibility = View.GONE
                    ivNotificationCount.visibility = View.GONE
                    ivChat.visibility = View.GONE
                    ivChatCount.visibility = View.GONE
                    ivSearch.visibility = View.GONE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivMore.visibility = View.VISIBLE
                    ivHeart.visibility = View.GONE
                    ivFavCount.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    tvCenterTitle.visibility = View.GONE
                    backIcon.visibility = View.GONE
                    tvTitle.visibility = View.VISIBLE
                    bottomNav.visibility = View.VISIBLE
                    removeShortFragment()


                }
                5->{
                    ivNotification.visibility = View.GONE
                    ivNotificationCount.visibility = View.GONE
                    ivChat.visibility = View.GONE
                    ivChatCount.visibility = View.GONE
                    ivSearch.visibility = View.GONE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivHeart.visibility = View.VISIBLE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    ivMore.visibility = View.GONE
                    tvCenterTitle.visibility = View.VISIBLE
                    tvCenterTitle.text = "AZRIUS"
                    tvTitle.visibility = View.GONE
                    backIcon.visibility = View.VISIBLE
                    bottomNav.visibility = View.VISIBLE

                    if (favouriteCount > 0){
                        binding.ivFavCount.visible()
                    }else{
                        binding.ivFavCount.gone()
                    }
                    removeShortFragment()

                }
                6->{
                    ivNotification.visibility = View.GONE
                    ivNotificationCount.visibility = View.GONE
                    ivChat.visibility = View.GONE
                    ivChatCount.visibility = View.GONE
                    ivSearch.visibility = View.GONE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivHeart.visibility = View.VISIBLE
                    ivFavCount.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    tvCenterTitle.visibility = View.VISIBLE
                    tvTitle.visibility = View.GONE
                    backIcon.visibility = View.VISIBLE
                    bottomNav.visibility = View.GONE
                    removeShortFragment()

                }
                7->{
                    ivNotification.visibility = View.GONE
                    ivNotificationCount.visibility = View.GONE
                    ivChatCount.visibility = View.GONE
                    ivChat.visibility = View.GONE
                    ivSearch.visibility = View.GONE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivHeart.visibility = View.GONE
                    ivFavCount.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    tvCenterTitle.visibility = View.VISIBLE
                    tvTitle.visibility = View.GONE
                    backIcon.visibility = View.VISIBLE
                    bottomNav.visibility = View.VISIBLE
                    removeShortFragment()
                }
                8->{
                    ivNotification.visibility = View.GONE
                    ivNotificationCount.visibility = View.GONE
                    ivChatCount.visibility = View.GONE
                    ivChat.visibility = View.GONE
                    ivSearch.visibility = View.GONE
                    ivBookmark.visibility = View.GONE
                    ivBookmarkCount.visibility = View.GONE
                    ivHeart.visibility = View.GONE
                    ivFavCount.visibility = View.GONE
                    ivSetting.visibility = View.GONE
                    ivShare.visibility = View.GONE
                    tvCenterTitle.visibility = View.VISIBLE
                    tvTitle.visibility = View.GONE
                    backIcon.visibility = View.VISIBLE
                    bottomNav.visibility = View.VISIBLE
                    view.visibility = View.VISIBLE
                    removeShortFragment()
                }
                9->{
                    toolbar.visibility = View.GONE
                    bottomNav.visibility = View.GONE
                    view.visibility = View.GONE
                    removeShortFragment()
                }
        }
            flBottomNavWrapper.visibility = bottomNav.visibility
        }
    }

    private fun applyDashboardToolbarStyle(type: Int) {
        val isDarkHeader = (type == 1 || type == 2)
        val backgroundColor = when (type) {
            1 -> ContextCompat.getColor(this, R.color.dashboard_primary)
            2 -> android.graphics.Color.parseColor("#06335C")
            else -> ContextCompat.getColor(this, R.color.white)
        }
        val foregroundColor = ContextCompat.getColor(
            this,
            if (isDarkHeader) R.color.white else R.color.black
        )
        val iconTint = ColorStateList.valueOf(foregroundColor)

        with(binding) {
            root.setBackgroundColor(backgroundColor)
            toolbar.setBackgroundColor(backgroundColor)
            tvTitle.setTextColor(foregroundColor)
            tvCenterTitle.setTextColor(foregroundColor)
            ivSearch.imageTintList = iconTint
            ivChat.imageTintList = iconTint
            ivNotification.imageTintList = iconTint

            val isDashboard = (type == 1)
            val sizePx = resources.getDimensionPixelSize(
                if (isDashboard) com.intuit.sdp.R.dimen._28sdp else com.intuit.sdp.R.dimen._22sdp
            )
            val padPx = if (isDashboard) resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp) else 0
            listOf(ivSearch, ivChat, ivNotification).forEach { icon ->
                val lp = icon.layoutParams
                lp.width = sizePx
                lp.height = sizePx
                icon.layoutParams = lp
                icon.setPadding(padPx, padPx, padPx, padPx)
                if (isDashboard) {
                    icon.setBackgroundResource(R.drawable.dashboard_icon_circle)
                } else {
                    icon.background = null
                }
            }

            window.statusBarColor = backgroundColor
            window.navigationBarColor = ContextCompat.getColor(this@HomeActivity, R.color.dashboard_background)
            WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = !isDarkHeader
        }
    }

    fun replaceFragment(fragment: Fragment){
        when(val homeFragment = (binding.viewPager.adapter as ViewPagerAdapter).getFragment(binding.viewPager.currentItem)){
            is HomeFragment->{
                Log.d("sdgsdgdg","sdgsdgdg")
                homeFragment.pauseVideo()
            }
        }
        when (fragment) {
            is ShopFragment -> showHideHomeIcon(5)
            is SearchProductFragment -> showHideHomeIcon(6)
            is FavouriteFragment -> showHideHomeIcon(8)
            is ShopDetailFragment, is CategoryDetailFragment, is AllShopCategoryFragment, is UserLikesFragment, is SuggetionForYouFragment, is SearchHomeFragment -> showHideHomeIcon(9)
        }
        supportFragmentManager.beginTransaction().replace(binding.fragmentContainer.id, fragment).addToBackStack(null).commit()
    }

    fun updateToolbarState() {
        val containerFragment = supportFragmentManager.findFragmentById(binding.fragmentContainer.id)
        if (containerFragment != null) {
            when (containerFragment) {
                is ShopFragment -> showHideHomeIcon(5)
                is SearchProductFragment -> showHideHomeIcon(6)
                is FavouriteFragment -> showHideHomeIcon(8)
                is ShopDetailFragment, is CategoryDetailFragment, is AllShopCategoryFragment, is UserLikesFragment, is SuggetionForYouFragment, is SearchHomeFragment -> showHideHomeIcon(9)
                else -> showHideHomeIcon(binding.viewPager.currentItem)
            }
        } else {
            showHideHomeIcon(binding.viewPager.currentItem)
        }
    }

    fun replaceIntroFragment(fragment: Fragment){
        supportFragmentManager.beginTransaction().replace(binding.fragmentContainer.id, fragment).commit()
    }

    fun removeFragment(){
        val fragment: Fragment? = supportFragmentManager.findFragmentById(binding.fragmentContainer.id)
        if (fragment != null){
            window.statusBarColor = getColor(R.color.white)
            window.navigationBarColor = getColor(R.color.white)
            if (supportFragmentManager.backStackEntryCount > 0) {
                supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
            }
            supportFragmentManager.beginTransaction().remove(fragment).commit()
        }
    }

    fun replaceShortFragment(fragment: Fragment){
        supportFragmentManager.beginTransaction().replace(binding.fragmentContainerShort.id, fragment).addToBackStack(null).commit()
    }

    fun removeShortFragment(){
        val fragment: Fragment? = supportFragmentManager.findFragmentById(binding.fragmentContainerShort.id)
        if (fragment != null){
            supportFragmentManager.beginTransaction().remove(fragment).commit()
        }
    }

    private fun showShareDialog(){
        val customDialog = Dialog(this)
        customDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val resetBinding = DialogShareBinding.inflate(layoutInflater)
        customDialog.setContentView(resetBinding.root)
        customDialog.window?.setGravity(Gravity.CENTER)
        customDialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        customDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        resetBinding.btnLink.text = buildString {
            append("https://app.azrius.co.uk/common_api/deepLinking/user?user_id=")
            append(getPreference("id", ""))
        }
        resetBinding.btnCopy.setOnClickListener {
            customDialog.dismiss()
            copyToClipboard("https://app.azrius.co.uk/common_api/deepLinking/user?user_id="+ getPreference("id",""))

        }

        resetBinding.ivCross.setOnClickListener {
            customDialog.dismiss()
        }
        customDialog.show()

    }


    private fun setTabBackgroundView(imageView: ImageView, textView: TextView, selectedIcon: Int) {
        with(binding) {
            ivHome.setImageResource(R.drawable.ic_bottom_nav_home_unselected)
            ivDash.setImageResource(R.drawable.ic_bottom_nav_dash_unselected)
            ivEvents.setImageResource(R.drawable.ic_bottom_nav_bible_unselected)
            ivShop.setImageResource(R.drawable.ic_bottom_nav_events_unselected)
            ivProfile.setImageResource(R.drawable.ic_bottom_nav_profile_unselected)

            llHomeContainer.setBackgroundResource(if (imageView == ivHome) R.drawable.bg_bottom_nav_pill else 0)
            llDashContainer.setBackgroundResource(if (imageView == ivDash) R.drawable.bg_bottom_nav_pill else 0)
            llEventContainer.setBackgroundResource(if (imageView == ivEvents) R.drawable.bg_bottom_nav_pill else 0)
            llShopContainer.setBackgroundResource(if (imageView == ivShop) R.drawable.bg_bottom_nav_pill else 0)
            llProfileContainer.setBackgroundResource(if (imageView == ivProfile) R.drawable.bg_bottom_nav_pill else 0)

            val unselectedFont = ResourcesCompat.getFont(this@HomeActivity, R.font.source_sans_3)
            val selectedFont = ResourcesCompat.getFont(this@HomeActivity, R.font.source_sans_3_bold)
            val unselectedColor = android.graphics.Color.parseColor("#8A94A0")
            val selectedColor = android.graphics.Color.parseColor("#1B5A96")

            tvHome.typeface = if (textView == tvHome) selectedFont else unselectedFont
            tvDash.typeface = if (textView == tvDash) selectedFont else unselectedFont
            tvEvents.typeface = if (textView == tvEvents) selectedFont else unselectedFont
            tvShop.typeface = if (textView == tvShop) selectedFont else unselectedFont
            tvProfile.typeface = if (textView == tvProfile) selectedFont else unselectedFont

            tvHome.setTextColor(if (textView == tvHome) selectedColor else unselectedColor)
            tvDash.setTextColor(if (textView == tvDash) selectedColor else unselectedColor)
            tvEvents.setTextColor(if (textView == tvEvents) selectedColor else unselectedColor)
            tvShop.setTextColor(if (textView == tvShop) selectedColor else unselectedColor)
            tvProfile.setTextColor(if (textView == tvProfile) selectedColor else unselectedColor)

            when (imageView) {
                ivHome -> ivHome.setImageResource(R.drawable.ic_bottom_nav_home_selected)
                ivDash -> ivDash.setImageResource(R.drawable.ic_bottom_nav_dash_selected)
                ivEvents -> ivEvents.setImageResource(R.drawable.ic_bottom_nav_bible_selected)
                ivShop -> ivShop.setImageResource(R.drawable.ic_bottom_nav_events_selected)
                ivProfile -> ivProfile.setImageResource(R.drawable.ic_bottom_nav_profile_selected)
                else -> imageView.setImageResource(selectedIcon)
            }
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipData = ClipData.newPlainText("label", text)
        clipboardManager.setPrimaryClip(clipData)
    }

    private fun setPopUpWindow(view1: View) {
        val menuBinding = MenuReportBinding.inflate(layoutInflater)

        val myPopupWindow = PopupWindow(
            menuBinding.root,
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            RelativeLayout.LayoutParams.WRAP_CONTENT,
            true
        )

        with(menuBinding){
            ivUser.setImageResource(R.drawable.share_icon)
            ivReportUser.setImageResource(R.drawable.bookmark_icon)
            ivBlockUser.setImageResource(R.drawable.setting_icon)

            tvNotDone.text = "Share Profile"
            tvHaveDone.text = "Saved Posts"
            tvBlockUser.text = "Settings"

            ivReward.visible()
            tvReward.visible()
            divider18.visible()

            tvNotDone.setOnClickListener {
                myPopupWindow.dismiss()
                val userName = getPreference("username","")

                val shareLink = buildString {
                    append("$userName invited you to join Azrius! Download the app today to join a supportive Christian community.\n")
                    append("https://app.azrius.co.uk/common_api/deepLinking/user?user_id=${getPreference("id","")}")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareLink)
                }

                startActivity(Intent.createChooser(intent, "Share Post"))

//                showShareDialog()
            }

            tvHaveDone.setOnClickListener {
                myPopupWindow.dismiss()
                startActivity(Intent(this@HomeActivity,BookmarkActivity::class.java))
            }

            tvBlockUser.setOnClickListener {
                myPopupWindow.dismiss()
                startActivity(Intent(this@HomeActivity,SettingActivity::class.java))
            }

            tvReward.setOnClickListener {
                myPopupWindow.dismiss()
                startActivity(Intent(this@HomeActivity, ReferralActivity::class.java))
            }
            ivReward.setOnClickListener {
                myPopupWindow.dismiss()
                startActivity(Intent(this@HomeActivity, ReferralActivity::class.java))
            }
        }

        myPopupWindow.showAsDropDown(view1, 0, -60)

    }

    fun faithBuilderDialog(){
        val customDialog = Dialog(this)
        customDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val faithBuilderDialogBinding = FaithBuilderDialogBinding.inflate(layoutInflater)
        customDialog.setContentView(faithBuilderDialogBinding.root)
        customDialog.window?.setGravity(Gravity.CENTER)
        customDialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        customDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        faithBuilderDialogBinding.ivClose.setOnClickListener {
            customDialog.dismiss()
        }
        faithBuilderDialogBinding.btnInviteFriends.setOnClickListener {
            customDialog.dismiss()
            startActivity(Intent(this,ReferralActivity::class.java))
        }
        customDialog.show()
    }

    private fun checkForAppUpdate() {
        val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(this)

        val appUpdateInfoTask = appUpdateManager.appUpdateInfo

        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo: AppUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
            ) {
                val availableVersionCode = appUpdateInfo.availableVersionCode()
                showUpdateDialog(availableVersionCode)

            }
        }.addOnFailureListener { exception ->
            Log.e("AppUpdate", "Failed to check for updates", exception)
        }
    }

    private fun showUpdateDialog(availableVersionCode: Int) {
        if (updateDialog?.isShowing == true) return

        updateDialog = Dialog(this)
        updateDialog!!.setContentView(R.layout.dialoag_app_update)

        // Make the dialog background transparent so the rounded corners show
        updateDialog!!.window?.setBackgroundDrawableResource(android.R.color.transparent)
        updateDialog!!.setCancelable(false)
        updateDialog!!.setCanceledOnTouchOutside(false)
        val tvMessage = updateDialog!!.findViewById<TextView>(R.id.tvMessage)
        val btnUpdate = updateDialog!!.findViewById<Button>(R.id.btnUpdate)
        val btnLater = updateDialog!!.findViewById<Button>(R.id.btnRemindLater)

        val currentVersion = getCurrentAppVersion(this).second
        tvMessage.text = "A new version of Azrius is now available. Update to get the latest improvements and enjoy a better experience."

        btnUpdate.setOnClickListener {
            openPlayStore()
            updateDialog!!.dismiss()
        }

        btnLater.setOnClickListener {
            updateDialog!!.dismiss()
        }

        updateDialog!!.show()
    }

    private fun openPlayStore() {
        val packageName = applicationContext.packageName
        Log.d("dskfjbdjkd", packageName)
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
        } catch (e: Exception) {
            // If Google Play Store app is not available, redirect to browser
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                )
            )
        }
    }

    private fun getCurrentAppVersion(context: Context): Pair<Long, String> {
        return try {
            val packageManager = context.packageManager
            val packageName = context.packageName

            val packageInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }

            // longVersionCode handles both old 'versionCode' and newer 'longVersionCode'
            val versionCode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }

            val versionName = packageInfo.versionName ?: "0.0.0"

            Pair(versionCode, versionName)
        } catch (e: Exception) {
            Pair(0L, "0.0.0")
        }
    }

    override fun onResume() {
        super.onResume()
        checkForAppUpdate()
    }

}
