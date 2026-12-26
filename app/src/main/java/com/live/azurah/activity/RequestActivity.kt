package com.live.azurah.activity

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
import com.google.android.material.tabs.TabLayoutMediator
import com.live.azurah.adapter.CategoryAdapter
import com.live.azurah.adapter.ViewPagerAdapter
import com.live.azurah.databinding.ActivityRequestBinding
import com.live.azurah.fragment.PrayerRequestFragment
import com.live.azurah.fragment.TestimoniesFragment
import com.live.azurah.model.CategoryModel
import com.live.azurah.model.CommunityCategoryResponse
import com.live.azurah.retrofit.LoaderDialog
import com.live.azurah.retrofit.Resource
import com.live.azurah.retrofit.Status
import com.live.azurah.util.ForumBottomSheets
import com.live.azurah.util.showCustomSnackbar
import com.live.azurah.viewmodel.CommonViewModel
import com.live.azurah.viewmodel.SharedViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Timer
import java.util.TimerTask

@AndroidEntryPoint
class RequestActivity : AppCompatActivity(), Observer<Resource<Any>> {
    private lateinit var binding: ActivityRequestBinding
    private val list = arrayOf("Prayer requests", "Testimonies")
    private lateinit var fragmentList: MutableList<Fragment>
    private lateinit var viewpagerAdapter: ViewPagerAdapter
    private val catList = ArrayList<CategoryModel>()
    private val viewModel by viewModels<CommonViewModel>()
    private var categoryAdapter: CategoryAdapter? = null
    private var type = "0"
    private var filterType = ""
    private var search = ""
    private var categoryId = "0"
    private var prayerCount = 0
    private var testimonyCount = 0
    private lateinit var sharedViewModel: SharedViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRequestBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.statusBarColor = Color.parseColor("#0068A5")
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false
        val headerTopPad = (10 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            binding.clBanner.updatePadding(top = systemBars.top + headerTopPad)
            view.updatePadding(
                left = systemBars.left,
                bottom = systemBars.bottom,
                right = systemBars.right,
                top = 0
            )
            insets
        }
        type = intent.getStringExtra("type") ?: ""
        sharedViewModel = ViewModelProvider(this)[SharedViewModel::class.java]
        binding.viewPager.isUserInputEnabled = false

        setCatAdapter()
        initData()
        initFragment()
        TabLayoutMediator(binding.tbLayout, binding.viewPager) { tab, position ->
            tab.text = list[position]
        }.attach()

        initListener()

        when (type) {
            "0" -> binding.viewPager.currentItem = 0
            else -> binding.viewPager.currentItem = 1
        }
    }

    fun updatePostCount(tabIndex: Int, count: Int) {
        if (tabIndex == 0) {
            prayerCount = count
        } else {
            testimonyCount = count
        }
        if (binding.viewPager.currentItem == tabIndex) {
            renderPostCount(count)
        }
    }

    private fun renderPostCount(count: Int) {
        binding.tvPostCount.text = if (count == 1) "1 post" else "$count posts"
    }

    private fun getPrayerCategoryList() {
        val map = HashMap<String, String>()
        map["page"] = "1"
        map["limit"] = "50"
        viewModel.getPrayerCategoryList(map, this).observe(this, this)
    }

    private fun getTestimonyCategoryList() {
        val map = HashMap<String, String>()
        map["page"] = "1"
        map["limit"] = "50"
        viewModel.getTestimonyCategoryList(map, this).observe(this, this)
    }

    private fun initListener() {
        with(binding) {
            backIcon.setOnClickListener {
                onBackPressedDispatcher.onBackPressed()
            }
            ivFilter.setOnClickListener {
                showSortBottomSheet()
            }
            btnAddPost.setOnClickListener {
                startActivity(Intent(this@RequestActivity, AddPrayerRequestTestimonies::class.java).apply {
                    putExtra("type", if (viewPager.currentItem == 0) "0" else "1")
                })
            }

            myPost.setOnClickListener {
                startActivity(Intent(this@RequestActivity, MyPostPrayerTestimonyActivity::class.java))
            }

            ivCross.setOnClickListener {
                etSearch.setText("")
            }
            etSearch.addTextChangedListener(object : TextWatcher {
                var delay: Long = 1000
                var timer = Timer()
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {
                }

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    timer.cancel()
                    timer.purge()
                    if (s.toString().isNotBlank()) {
                        ivCross.visibility = View.VISIBLE
                    } else {
                        ivCross.visibility = View.GONE
                    }
                }

                override fun afterTextChanged(s: Editable?) {
                    timer = Timer()
                    timer.schedule(object : TimerTask() {
                        override fun run() {
                            lifecycleScope.launch(Dispatchers.Main) {
                                search = s.toString().trim()
                                sharedViewModel.setSearchChat(search)
                            }
                        }
                    }, delay)
                }
            })

            binding.viewPager.registerOnPageChangeCallback(object : OnPageChangeCallback() {
                override fun onPageScrolled(
                    position: Int,
                    positionOffset: Float,
                    positionOffsetPixels: Int
                ) {
                }

                override fun onPageSelected(position: Int) {
                    when (position) {
                        0 -> {
                            categoryId = "0"
                            sharedViewModel.setCategoryId(Pair("", filterType))
                            getPrayerCategoryList()
                            tvTitle.text = "Prayer Requests"
                            tvBannerSubtitle.text = "Share what's on your heart and pray for one another."
                            tvBannerActionText.text = "+ Share a prayer request"
                            etSearch.hint = "Search prayer requests"
                            renderPostCount(prayerCount)
                        }
                        1 -> {
                            categoryId = "0"
                            sharedViewModel.setCategoryId(Pair("", filterType))
                            getTestimonyCategoryList()
                            tvTitle.text = "Testimonies"
                            tvBannerSubtitle.text = "Celebrate what God has done."
                            tvBannerActionText.text = "+ Share a testimony"
                            etSearch.hint = "Search testimonies"
                            renderPostCount(testimonyCount)
                        }
                    }
                }

                override fun onPageScrollStateChanged(state: Int) {
                }
            })
        }
    }

    private fun initData() {
        fragmentList = ArrayList()
        fragmentList.add(PrayerRequestFragment())
        fragmentList.add(TestimoniesFragment())
    }

    private fun initFragment() {
        viewpagerAdapter = ViewPagerAdapter(fragmentList, this)
        binding.viewPager.adapter = viewpagerAdapter
    }

    private fun setCatAdapter() {
        categoryAdapter = CategoryAdapter(this, catList, useSolidBlueSelection = true)
        binding.rvCategory.adapter = categoryAdapter

        categoryAdapter?.categoryListener = { _, model ->
            categoryId = model.id.toString()
            sharedViewModel.setCategoryId(Pair(categoryId, filterType))
        }
    }

    fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction().replace(binding.fragmentContainer.id, fragment).addToBackStack(null).commit()
    }

    override fun onChanged(value: Resource<Any>) {
        when (value.status) {
            Status.SUCCESS -> {
                LoaderDialog.dismiss()
                when (value.data) {
                    is CommunityCategoryResponse -> {
                        catList.clear()
                        value.data.body?.data?.let {
                            val list = it.map { CategoryModel(name = it?.name.toString(), id = it?.id.toString()) }
                            catList.add(CategoryModel(name = "All", id = "0"))
                            catList.addAll(list)
                            catList.firstOrNull()?.isSelected = true
                        }
                        categoryAdapter?.notifyDataSetChanged()
                    }
                }
            }

            Status.LOADING -> {
                LoaderDialog.dismiss()
            }

            Status.ERROR -> {
                LoaderDialog.dismiss()
                showCustomSnackbar(this, binding.root, value.message.toString())
            }
        }
    }

    private fun showSortBottomSheet() {
        ForumBottomSheets.showSortByBottomSheet(this, filterType) { nextFilter ->
            filterType = nextFilter
            sharedViewModel.setCategoryId(Pair(categoryId, filterType))
        }
    }
}
