package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.velvet.VelvetAnimationEngine;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.SelectAnimatedEmojiDialog;

/**
 * Native VelvetGram Local Premium, Privacy & Power Features screen.
 */
public class VelvetFeaturesActivity extends BaseFragment implements NotificationCenter.NotificationCenterDelegate {

    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_CHECK = 1;
    private static final int VIEW_TYPE_SHADOW = 2;
    private static final int VIEW_TYPE_INFO = 3;
    private static final int VIEW_TYPE_SETTINGS = 4;

    private RecyclerListView listView;
    private ListAdapter listAdapter;
    private SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow emojiStatusPopup;

    private int rowCount;
    private int premiumHeaderRow;
    private int localPremiumRow;
    private int localPremiumBadgeRow;
    private int localEmojiStatusRow;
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
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.userEmojiStatusUpdated);
        return true;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (emojiStatusPopup != null) {
            emojiStatusPopup.dismiss();
            emojiStatusPopup = null;
        }
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.userEmojiStatusUpdated);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshGlassChrome();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Nullable
    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    private void refreshGlassChrome() {
        if (simpleActionBar != null) {
            simpleActionBar.updateColors();
            simpleActionBar.updateButtonsGlassColors();
            simpleActionBar.invalidate();
        }
        glassEngine.updateColors();
        glassEngine.invalidate();
        if (fragmentView != null) {
            fragmentView.invalidate();
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didSetNewTheme) {
            refreshGlassChrome();
            if (listView != null) {
                listView.invalidateItemDecorations();
                listView.invalidate();
            }
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        } else if (id == NotificationCenter.userEmojiStatusUpdated) {
            if (listAdapter != null && localEmojiStatusRow >= 0) {
                listAdapter.notifyItemChanged(localEmojiStatusRow);
            }
        }
    }

    private void updateRows() {
        rowCount = 0;
        premiumHeaderRow = rowCount++;
        localPremiumRow = rowCount++;
        localPremiumBadgeRow = rowCount++;
        localEmojiStatusRow = rowCount++;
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
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(LocaleController.getString(R.string.VelvetFeaturesTitle));
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        VelvetGlassWidgets.AmbientFrameLayout frameLayout = new VelvetGlassWidgets.AmbientFrameLayout(context);
        fragmentView = frameLayout;

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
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
                syncLocalPremiumUserState();
                updateCheck(view, VelvetConfig.localPremiumEnabled);
                if (listAdapter != null && localEmojiStatusRow >= 0) {
                    listAdapter.notifyItemChanged(localEmojiStatusRow);
                }
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.currentUserPremiumStatusChanged);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, org.telegram.messenger.MessagesController.UPDATE_MASK_EMOJI_STATUS);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            } else if (position == localPremiumBadgeRow) {
                VelvetConfig.localPremiumBadge = !VelvetConfig.localPremiumBadge;
                VelvetConfig.saveConfig();
                updateCheck(view, VelvetConfig.localPremiumBadge);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
            } else if (position == localEmojiStatusRow) {
                showEmojiStatusPicker(view);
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

    private void syncLocalPremiumUserState() {
        UserConfig uc = UserConfig.getInstance(currentAccount);
        TLRPC.User self = uc.getCurrentUser();
        if (self != null && !uc.isRealPremium()) {
            int nowSec = getConnectionsManager().getCurrentTime();
            VelvetConfig.syncLocalEmojiStatusOnToggle(self, false, nowSec);
            TLRPC.User cached = getMessagesController().getUser(self.id);
            if (cached != null && cached != self) {
                VelvetConfig.syncLocalEmojiStatusOnToggle(cached, false, nowSec);
            }
            uc.saveConfig(true);
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.userEmojiStatusUpdated, self);
        }
    }

    private void updateCheck(View view, boolean checked) {
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(checked);
        }
    }

    private void showEmojiStatusPicker(View anchor) {
        if (getParentActivity() == null || emojiStatusPopup != null) {
            return;
        }
        if (!VelvetConfig.localPremiumEnabled && !UserConfig.getInstance(currentAccount).isRealPremium()) {
            VelvetConfig.localPremiumEnabled = true;
            VelvetConfig.saveConfig();
            if (listAdapter != null) {
                listAdapter.notifyItemChanged(localPremiumRow);
            }
        }
        SelectAnimatedEmojiDialog.preload(currentAccount);
        final SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[] popup = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[1];
        SelectAnimatedEmojiDialog popupLayout = new SelectAnimatedEmojiDialog(
                this,
                getContext(),
                true,
                0,
                SelectAnimatedEmojiDialog.TYPE_EMOJI_STATUS,
                getResourceProvider()
        ) {
            @Override
            protected void onEmojiSelected(View emojiView, Long documentId, TLRPC.Document document, TL_stars.TL_starGiftUnique gift, Integer until) {
                final TLRPC.EmojiStatus emojiStatus;
                if (documentId == null) {
                    emojiStatus = new TLRPC.TL_emojiStatusEmpty();
                } else {
                    TLRPC.TL_emojiStatus status = new TLRPC.TL_emojiStatus();
                    status.document_id = documentId;
                    if (until != null) {
                        status.flags |= 1;
                        status.until = until;
                    }
                    emojiStatus = status;
                }
                getMessagesController().updateEmojiStatus(emojiStatus, gift);
                if (listAdapter != null) {
                    listAdapter.notifyItemChanged(localEmojiStatusRow);
                }
                BulletinFactory.of(VelvetFeaturesActivity.this).createSimpleBulletin(
                        R.raw.done,
                        LocaleController.getString(documentId != null
                                ? R.string.VelvetLocalEmojiStatusSaved
                                : R.string.VelvetLocalEmojiStatusCleared)
                ).show();
                if (popup[0] != null) {
                    emojiStatusPopup = null;
                    popup[0].dismiss();
                }
            }
        };
        TLRPC.User self = UserConfig.getInstance(currentAccount).getCurrentUser();
        Long currentDocId = UserObject.getEmojiStatusDocumentId(self);
        if (currentDocId != null) {
            popupLayout.setSelected(currentDocId);
        }
        if (self != null && DialogObject.getEmojiStatusUntil(self.emoji_status) > 0) {
            popupLayout.setExpireDateHint(DialogObject.getEmojiStatusUntil(self.emoji_status));
        }
        popupLayout.setSaveState(1);
        popup[0] = emojiStatusPopup = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow(
                popupLayout,
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT
        ) {
            @Override
            public void dismiss() {
                super.dismiss();
                emojiStatusPopup = null;
            }
        };
        View target = anchor != null ? anchor : simpleActionBar;
        popup[0].showAsDropDown(target, dp(16), 0, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        popup[0].dimBehind();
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
            int type = holder.getItemViewType();
            return type == VIEW_TYPE_CHECK || type == VIEW_TYPE_SETTINGS;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == premiumHeaderRow || position == toolsHeaderRow) {
                return VIEW_TYPE_HEADER;
            } else if (position == premiumShadowRow) {
                return VIEW_TYPE_SHADOW;
            } else if (position == footerRow) {
                return VIEW_TYPE_INFO;
            } else if (position == localEmojiStatusRow) {
                return VIEW_TYPE_SETTINGS;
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
                case VIEW_TYPE_SETTINGS:
                    view = new TextSettingsCell(mContext);
                    view.setBackgroundColor(Color.TRANSPARENT);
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
            } else if (viewType == VIEW_TYPE_SETTINGS) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                if (position == localEmojiStatusRow) {
                    TLRPC.User self = UserConfig.getInstance(currentAccount).getCurrentUser();
                    Long docId = UserObject.getEmojiStatusDocumentId(self);
                    String statusLabel = docId != null
                            ? LocaleController.getString(R.string.VelvetLocalEmojiStatusSet)
                            : LocaleController.getString(R.string.VelvetLocalEmojiStatusDefault);
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.VelvetLocalEmojiStatus),
                            statusLabel,
                            true
                    );
                }
            } else if (viewType == VIEW_TYPE_INFO) {
                TextInfoPrivacyCell info = (TextInfoPrivacyCell) holder.itemView;
                info.setText(LocaleController.getString(R.string.VelvetFeaturesFooter));
            }
        }
    }
}
