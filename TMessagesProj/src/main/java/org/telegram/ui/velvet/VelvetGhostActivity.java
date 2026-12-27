package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.velvet.VelvetAnimationEngine;
import org.telegram.messenger.velvet.VelvetColorMath;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.messenger.velvet.VelvetGhostEngine;
import org.telegram.messenger.velvet.VelvetThemeEngine;
import org.telegram.tgnet.TLRPC;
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

/**
 * Native VelvetGram Ghost Mode control center (AyuGram-grade stealth controls).
 */
public class VelvetGhostActivity extends BaseFragment implements NotificationCenter.NotificationCenterDelegate {

    private static final int VIEW_TYPE_BANNER = 0;
    private static final int VIEW_TYPE_HEADER = 1;
    private static final int VIEW_TYPE_CHECK = 2;
    private static final int VIEW_TYPE_SETTINGS = 3;
    private static final int VIEW_TYPE_SHADOW = 4;
    private static final int VIEW_TYPE_INFO = 5;

    private RecyclerListView listView;
    private ListAdapter listAdapter;

    private int rowCount;
    private int bannerRow;
    private int masterRow;
    private int masterShadowRow;
    private int stealthHeaderRow;
    private int dontReadMsgRow;
    private int dontReadStoriesRow;
    private int dontSendOnlineRow;
    private int dontSendTypingRow;
    private int stealthShadowRow;
    private int behaviorHeaderRow;
    private int offlineAfterSendRow;
    private int readOnSendRow;
    private int behaviorShadowRow;
    private int resetRow;
    private int footerRow;

    @Override
    public boolean onFragmentCreate() {
        super.onFragmentCreate();
        VelvetConfig.loadConfig();
        updateRows();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        getNotificationCenter().addObserver(this, NotificationCenter.updateInterfaces);
        if (VelvetGhostEngine.shouldShowRealSelfLastSeen()) {
            VelvetGhostEngine.refreshSelfStatusFromServer(currentAccount, false);
        }
        return true;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        getNotificationCenter().removeObserver(this, NotificationCenter.updateInterfaces);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshGlassChrome();
        if (VelvetGhostEngine.shouldShowRealSelfLastSeen()) {
            VelvetGhostEngine.refreshSelfStatusFromServer(currentAccount, false);
        }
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
        } else if (id == NotificationCenter.updateInterfaces) {
            int mask = (args != null && args.length > 0 && args[0] instanceof Integer) ? (Integer) args[0] : 0;
            if ((mask & MessagesController.UPDATE_MASK_STATUS) != 0 && listAdapter != null) {
                listAdapter.notifyItemChanged(bannerRow);
            }
        }
    }

    private void updateRows() {
        rowCount = 0;
        bannerRow = rowCount++;
        masterRow = rowCount++;
        masterShadowRow = rowCount++;

        stealthHeaderRow = rowCount++;
        dontReadMsgRow = rowCount++;
        dontReadStoriesRow = rowCount++;
        dontSendOnlineRow = rowCount++;
        dontSendTypingRow = rowCount++;
        stealthShadowRow = rowCount++;

        behaviorHeaderRow = rowCount++;
        offlineAfterSendRow = rowCount++;
        readOnSendRow = rowCount++;
        behaviorShadowRow = rowCount++;

        resetRow = rowCount++;
        footerRow = rowCount++;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(LocaleController.getString(R.string.VelvetGhostTitle));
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
            if (position == masterRow) {
                boolean enabled = VelvetGhostEngine.toggleGhostMode(currentAccount);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(enabled);
                }
                listAdapter.notifyItemChanged(bannerRow);
                BulletinFactory.of(this).createSimpleBulletin(
                        R.drawable.msg_stories_stealth,
                        LocaleController.getString(enabled ? R.string.VelvetGhostToastOn : R.string.VelvetGhostToastOff)
                ).show();
            } else if (position == dontReadMsgRow) {
                VelvetConfig.ghostDontReadMessages = !VelvetConfig.ghostDontReadMessages;
                saveAndUpdateCheck(view, VelvetConfig.ghostDontReadMessages);
            } else if (position == dontReadStoriesRow) {
                VelvetConfig.ghostDontReadStories = !VelvetConfig.ghostDontReadStories;
                saveAndUpdateCheck(view, VelvetConfig.ghostDontReadStories);
            } else if (position == dontSendOnlineRow) {
                VelvetConfig.ghostDontSendOnline = !VelvetConfig.ghostDontSendOnline;
                saveAndUpdateCheck(view, VelvetConfig.ghostDontSendOnline);
                if (VelvetConfig.ghostModeEnabled && VelvetConfig.ghostDontSendOnline) {
                    VelvetGhostEngine.sendOfflineStatusNow(currentAccount);
                }
                getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_STATUS);
            } else if (position == dontSendTypingRow) {
                VelvetConfig.ghostDontSendTyping = !VelvetConfig.ghostDontSendTyping;
                saveAndUpdateCheck(view, VelvetConfig.ghostDontSendTyping);
            } else if (position == offlineAfterSendRow) {
                VelvetConfig.ghostOfflineAfterSend = !VelvetConfig.ghostOfflineAfterSend;
                saveAndUpdateCheck(view, VelvetConfig.ghostOfflineAfterSend);
            } else if (position == readOnSendRow) {
                VelvetConfig.ghostReadOnSend = !VelvetConfig.ghostReadOnSend;
                saveAndUpdateCheck(view, VelvetConfig.ghostReadOnSend);
            }
        });

        return fragmentView;
    }

    private void saveAndUpdateCheck(View view, boolean checked) {
        VelvetConfig.saveConfig();
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(checked);
        }
        if (listAdapter != null) {
            listAdapter.notifyItemChanged(bannerRow);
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
            int pos = holder.getAdapterPosition();
            return pos == masterRow
                    || pos == dontReadMsgRow
                    || pos == dontReadStoriesRow
                    || pos == dontSendOnlineRow
                    || pos == dontSendTypingRow
                    || pos == offlineAfterSendRow
                    || pos == readOnSendRow;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == bannerRow) {
                return VIEW_TYPE_BANNER;
            } else if (position == stealthHeaderRow || position == behaviorHeaderRow) {
                return VIEW_TYPE_HEADER;
            } else if (position == resetRow) {
                return VIEW_TYPE_SETTINGS;
            } else if (position == masterShadowRow || position == stealthShadowRow || position == behaviorShadowRow) {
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
                case VIEW_TYPE_BANNER:
                    view = new GhostStatusBanner(mContext);
                    view.setTag(RecyclerListView.TAG_NOT_SECTION);
                    break;
                case VIEW_TYPE_HEADER:
                    view = new HeaderCell(mContext);
                    view.setBackgroundColor(Color.TRANSPARENT);
                    break;
                case VIEW_TYPE_SETTINGS:
                    view = new VelvetGlassWidgets.DangerGlassButtonCell(mContext);
                    view.setTag(RecyclerListView.TAG_NOT_SECTION);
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
            if (viewType == VIEW_TYPE_BANNER) {
                ((GhostStatusBanner) holder.itemView).refresh(currentAccount);
            } else if (viewType == VIEW_TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
                if (position == stealthHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetGhostSectionStealth));
                } else if (position == behaviorHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetGhostSectionBehavior));
                }
            } else if (viewType == VIEW_TYPE_SETTINGS) {
                ((VelvetGlassWidgets.DangerGlassButtonCell) holder.itemView).bind(
                        LocaleController.getString(R.string.VelvetGhostReset),
                        v -> {
                            VelvetConfig.resetGhostDefaults();
                            listAdapter.notifyDataSetChanged();
                            getNotificationCenter().postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_STATUS);
                            BulletinFactory.of(VelvetGhostActivity.this).createSimpleBulletin(
                                    R.raw.done,
                                    LocaleController.getString(R.string.VelvetGhostResetDone)
                            ).show();
                        }
                );
            } else if (viewType == VIEW_TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                if (position == masterRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetGhostMaster),
                            LocaleController.getString(R.string.VelvetGhostMasterDesc),
                            VelvetConfig.ghostModeEnabled,
                            true,
                            false
                    );
                } else if (position == dontReadMsgRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetGhostDontReadMsg),
                            LocaleController.getString(R.string.VelvetGhostDontReadMsgDesc),
                            VelvetConfig.ghostDontReadMessages,
                            true,
                            true
                    );
                } else if (position == dontReadStoriesRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetGhostDontReadStories),
                            LocaleController.getString(R.string.VelvetGhostDontReadStoriesDesc),
                            VelvetConfig.ghostDontReadStories,
                            true,
                            true
                    );
                } else if (position == dontSendOnlineRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetGhostDontSendOnline),
                            LocaleController.getString(R.string.VelvetGhostDontSendOnlineDesc),
                            VelvetConfig.ghostDontSendOnline,
                            true,
                            true
                    );
                } else if (position == dontSendTypingRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetGhostDontSendTyping),
                            LocaleController.getString(R.string.VelvetGhostDontSendTypingDesc),
                            VelvetConfig.ghostDontSendTyping,
                            true,
                            false
                    );
                } else if (position == offlineAfterSendRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetGhostOfflineAfterSend),
                            LocaleController.getString(R.string.VelvetGhostOfflineAfterSendDesc),
                            VelvetConfig.ghostOfflineAfterSend,
                            true,
                            true
                    );
                } else if (position == readOnSendRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetGhostReadOnSend),
                            LocaleController.getString(R.string.VelvetGhostReadOnSendDesc),
                            VelvetConfig.ghostReadOnSend,
                            true,
                            false
                    );
                }
            } else if (viewType == VIEW_TYPE_INFO) {
                TextInfoPrivacyCell info = (TextInfoPrivacyCell) holder.itemView;
                info.setText(LocaleController.getString(R.string.VelvetGhostFooter));
            }
        }
    }

    /**
     * Liquid-glass status card showing live Ghost Mode state and real Telegram last-seen timestamp.
     */
    private static class GhostStatusBanner extends FrameLayout {
        private final LinearLayout card;
        private final ImageView icon;
        private final TextView title;
        private final TextView subtitle;

        GhostStatusBanner(Context context) {
            super(context);
            setPadding(dp(12), dp(12), dp(12), dp(8));

            card = new LinearLayout(context);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            icon = new ImageView(context);
            icon.setImageResource(R.drawable.msg_stories_stealth);
            card.addView(icon, LayoutHelper.createLinear(28, 28, 0, 0, 14, 0));

            LinearLayout textCol = new LinearLayout(context);
            textCol.setOrientation(LinearLayout.VERTICAL);
            card.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));

            title = new TextView(context);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            title.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            textCol.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            subtitle = new TextView(context);
            subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            textCol.addView(subtitle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 3, 0, 0));
        }

        void refresh(int account) {
            boolean active = VelvetConfig.ghostModeEnabled;
            boolean isDark = Theme.isCurrentThemeDark();
            boolean amoled = isDark && VelvetConfig.pureAmoledEnabled;
            int accent = VelvetThemeEngine.resolveEffectiveAccent(getContext(), isDark);
            int textOnAccent = VelvetColorMath.deriveTextOnAccent(accent);

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(VelvetConfig.cardRadiusDp));
            if (active) {
                boolean monoDark = isDark && VelvetColorMath.isMonochrome(accent);
                if (monoDark) {
                    // Smoked pearl Liquid Glass banner on Dark/AMOLED + White accent
                    int[] glassStops = VelvetColorMath.computeGlassBubbleOutStops(accent, true, amoled, 0.8f);
                    bg.setOrientation(GradientDrawable.Orientation.TL_BR);
                    bg.setColors(glassStops);
                    bg.setStroke(dp(1), 0x80FFFFFF);
                    int fg = 0xFFFFFFFF;
                    icon.setColorFilter(fg);
                    title.setTextColor(fg);
                    subtitle.setTextColor(0xD6E2E8F0);
                } else {
                    bg.setColor(VelvetColorMath.withAlpha(accent, isDark ? 198 : 225));
                    bg.setStroke(dp(1), VelvetColorMath.withAlpha(0xFFFFFFFF, 128));
                    icon.setColorFilter(textOnAccent);
                    title.setTextColor(textOnAccent);
                    subtitle.setTextColor(VelvetColorMath.withAlpha(textOnAccent, 215));
                }
                title.setText(LocaleController.getString(R.string.VelvetGhostStatusOn));

                TLRPC.User self = null;
                try {
                    long selfId = UserConfig.getInstance(account).getClientUserId();
                    self = MessagesController.getInstance(account).getUser(selfId);
                    if (self == null) {
                        self = UserConfig.getInstance(account).getCurrentUser();
                    }
                } catch (Throwable ignored) {
                }
                if (self != null && VelvetGhostEngine.shouldShowRealSelfLastSeen()) {
                    String statusStr = LocaleController.formatUserStatus(account, self);
                    subtitle.setText(LocaleController.formatString(R.string.VelvetGhostLiveStatus, statusStr));
                    subtitle.setVisibility(VISIBLE);
                } else {
                    subtitle.setVisibility(GONE);
                }
            } else {
                int cardFill = VelvetColorMath.computeGlassCardFill(
                        amoled ? VelvetColorMath.COLOR_AMOLED_SURFACE : (isDark ? 0xFF181824 : 0xFFFFFFFF),
                        accent, isDark, amoled, 0.78f
                );
                bg.setColor(cardFill);
                bg.setStroke(dp(1), VelvetColorMath.computeGlassRimColor(accent, isDark, 0.78f));
                int muted = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
                icon.setColorFilter(muted);
                title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                title.setText(LocaleController.getString(R.string.VelvetGhostStatusOff));
                subtitle.setVisibility(GONE);
            }
            card.setBackground(bg);
        }
    }
}
