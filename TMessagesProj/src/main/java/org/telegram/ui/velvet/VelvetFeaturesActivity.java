package org.telegram.ui.velvet;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.velvet.VelvetAnimationEngine;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

/**
 * Native VelvetGram Local Premium, Privacy & Power Features screen.
 */
public class VelvetFeaturesActivity extends BaseFragment implements NotificationCenter.NotificationCenterDelegate {

    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_CHECK = 1;
    private static final int VIEW_TYPE_SHADOW = 2;
    private static final int VIEW_TYPE_INFO = 3;

    private RecyclerListView listView;
    private ListAdapter listAdapter;

    private int rowCount;
    private int premiumHeaderRow;
    private int localPremiumRow;
    private int localPremiumBadgeRow;
    private int hideSponsoredRow;
    private int unlockIconsRow;
    private int hideUpsellsRow;
    private int premiumShadowRow;

    private int toolsHeaderRow;
    private int allowSaveRestrictedRow;
    private int hidePhoneRow;
    private int showSecondsRow;
    private int confirmCallRow;
    private int hideStoriesRow;
    private int footerRow;

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        VelvetConfig.loadConfig();
        updateRows();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        return true;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didSetNewTheme) {
            if (fragmentView != null) {
                fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
            }
            if (actionBar != null) {
                actionBar.setBackgroundColor(Theme.getColor(Theme.key_actionBarDefault));
                actionBar.setTitleColor(Theme.getColor(Theme.key_actionBarDefaultTitle));
                actionBar.setItemsColor(Theme.getColor(Theme.key_actionBarDefaultIcon), false);
            }
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        }
    }

    private void updateRows() {
        rowCount = 0;
        premiumHeaderRow = rowCount++;
        localPremiumRow = rowCount++;
        localPremiumBadgeRow = rowCount++;
        hideSponsoredRow = rowCount++;
        unlockIconsRow = rowCount++;
        hideUpsellsRow = rowCount++;
        premiumShadowRow = rowCount++;

        toolsHeaderRow = rowCount++;
        allowSaveRestrictedRow = rowCount++;
        hidePhoneRow = rowCount++;
        showSecondsRow = rowCount++;
        confirmCallRow = rowCount++;
        hideStoriesRow = rowCount++;
        footerRow = rowCount++;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString(R.string.VelvetFeaturesTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        FrameLayout frameLayout = new FrameLayout(context);
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = frameLayout;

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        listView.setSections(true);
        listAdapter = new ListAdapter(context);
        listView.setAdapter(listAdapter);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.post(() -> VelvetAnimationEngine.animateListEntrance(listView));

        listView.setOnItemClickListener((view, position) -> {
            if (getParentActivity() == null) {
                return;
            }
            if (position == localPremiumRow) {
                VelvetConfig.localPremiumEnabled = !VelvetConfig.localPremiumEnabled;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.localPremiumEnabled);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.currentUserPremiumStatusChanged);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            } else if (position == localPremiumBadgeRow) {
                VelvetConfig.localPremiumBadge = !VelvetConfig.localPremiumBadge;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.localPremiumBadge);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            } else if (position == hideSponsoredRow) {
                VelvetConfig.hideSponsoredMessages = !VelvetConfig.hideSponsoredMessages;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.hideSponsoredMessages);
            } else if (position == unlockIconsRow) {
                VelvetConfig.unlockAllAppIcons = !VelvetConfig.unlockAllAppIcons;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.unlockAllAppIcons);
            } else if (position == hideUpsellsRow) {
                VelvetConfig.hidePremiumUpsells = !VelvetConfig.hidePremiumUpsells;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.hidePremiumUpsells);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            } else if (position == allowSaveRestrictedRow) {
                VelvetConfig.allowSaveRestricted = !VelvetConfig.allowSaveRestricted;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.allowSaveRestricted);
            } else if (position == hidePhoneRow) {
                VelvetConfig.hidePhoneNumber = !VelvetConfig.hidePhoneNumber;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.hidePhoneNumber);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            } else if (position == showSecondsRow) {
                VelvetConfig.showSecondsInTime = !VelvetConfig.showSecondsInTime;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.showSecondsInTime);
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, false, false);
            } else if (position == confirmCallRow) {
                VelvetConfig.confirmBeforeCall = !VelvetConfig.confirmBeforeCall;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.confirmBeforeCall);
            } else if (position == hideStoriesRow) {
                VelvetConfig.hideStories = !VelvetConfig.hideStories;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.hideStories);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.storiesUpdated);
            }
        });

        return fragmentView;
    }

    private void updateCheck(View view, boolean checked) {
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(checked);
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {
        private final Context mContext;

        ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == VIEW_TYPE_CHECK;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == premiumHeaderRow || position == toolsHeaderRow) {
                return VIEW_TYPE_HEADER;
            } else if (position == premiumShadowRow) {
                return VIEW_TYPE_SHADOW;
            } else if (position == footerRow) {
                return VIEW_TYPE_INFO;
            }
            return VIEW_TYPE_CHECK;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case VIEW_TYPE_HEADER:
                    view = new HeaderCell(mContext);
                    view.setBackgroundColor(Color.TRANSPARENT);
                    break;
                case VIEW_TYPE_SHADOW:
                    view = new ShadowSectionCell(mContext);
                    break;
                case VIEW_TYPE_INFO:
                    view = new TextInfoPrivacyCell(mContext);
                    break;
                case VIEW_TYPE_CHECK:
                default:
                    view = new TextCheckCell(mContext);
                    view.setBackgroundColor(Color.TRANSPARENT);
                    break;
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int viewType = holder.getItemViewType();
            if (viewType == VIEW_TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
                if (position == premiumHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetSectionPerks));
                } else if (position == toolsHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetSectionPrivacyTools));
                }
            } else if (viewType == VIEW_TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                if (position == localPremiumRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetLocalPremium),
                            LocaleController.getString(R.string.VelvetLocalPremiumDesc),
                            VelvetConfig.localPremiumEnabled,
                            true,
                            true
                    );
                } else if (position == localPremiumBadgeRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetLocalPremiumBadge),
                            LocaleController.getString(R.string.VelvetLocalPremiumBadgeDesc),
                            VelvetConfig.localPremiumBadge,
                            true,
                            true
                    );
                } else if (position == hideSponsoredRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetHideSponsored),
                            LocaleController.getString(R.string.VelvetHideSponsoredDesc),
                            VelvetConfig.hideSponsoredMessages,
                            true,
                            true
                    );
                } else if (position == unlockIconsRow) {
                    cell.setTextAndCheck(
                            LocaleController.getString(R.string.VelvetUnlockAppIcons),
                            VelvetConfig.unlockAllAppIcons,
                            true
                    );
                } else if (position == hideUpsellsRow) {
                    cell.setTextAndCheck(
                            LocaleController.getString(R.string.VelvetHideUpsells),
                            VelvetConfig.hidePremiumUpsells,
                            false
                    );
                } else if (position == allowSaveRestrictedRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetAllowSaveRestricted),
                            LocaleController.getString(R.string.VelvetAllowSaveRestrictedDesc),
                            VelvetConfig.allowSaveRestricted,
                            true,
                            true
                    );
                } else if (position == hidePhoneRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetHidePhoneNumber),
                            LocaleController.getString(R.string.VelvetHidePhoneNumberDesc),
                            VelvetConfig.hidePhoneNumber,
                            true,
                            true
                    );
                } else if (position == showSecondsRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetShowSeconds),
                            LocaleController.getString(R.string.VelvetShowSecondsDesc),
                            VelvetConfig.showSecondsInTime,
                            true,
                            true
                    );
                } else if (position == confirmCallRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetConfirmCall),
                            LocaleController.getString(R.string.VelvetConfirmCallDesc),
                            VelvetConfig.confirmBeforeCall,
                            true,
                            true
                    );
                } else if (position == hideStoriesRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetHideStories),
                            LocaleController.getString(R.string.VelvetHideStoriesDesc),
                            VelvetConfig.hideStories,
                            true,
                            false
                    );
                }
            } else if (viewType == VIEW_TYPE_INFO) {
                TextInfoPrivacyCell info = (TextInfoPrivacyCell) holder.itemView;
                info.setText(LocaleController.getString(R.string.VelvetFeaturesFooter));
            }
        }
    }
}
