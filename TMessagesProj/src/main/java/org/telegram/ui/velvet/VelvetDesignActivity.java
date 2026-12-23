package org.telegram.ui.velvet;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.velvet.VelvetAnimationEngine;
import org.telegram.messenger.velvet.VelvetColorMath;
import org.telegram.messenger.velvet.VelvetConfig;
import org.telegram.messenger.velvet.VelvetThemeEngine;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Premium.PremiumFeatureBottomSheet;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LauncherIconController;
import org.telegram.ui.PremiumPreviewFragment;

/**
 * Native VelvetGram Design control center.
 * Zero plugin runtime overhead — every control binds directly to {@link VelvetConfig},
 * {@link VelvetThemeEngine}, and {@link VelvetAnimationEngine} with real-time live preview.
 */
public class VelvetDesignActivity extends BaseFragment implements NotificationCenter.NotificationCenterDelegate {

    private static final int VIEW_TYPE_PREVIEW = 0;
    private static final int VIEW_TYPE_PRESETS = 1;
    private static final int VIEW_TYPE_HEADER = 2;
    private static final int VIEW_TYPE_SWATCHES = 3;
    private static final int VIEW_TYPE_CHECK = 4;
    private static final int VIEW_TYPE_SLIDER = 5;
    private static final int VIEW_TYPE_SETTINGS = 6;
    private static final int VIEW_TYPE_ICONS = 7;
    private static final int VIEW_TYPE_SHADOW = 8;
    private static final int VIEW_TYPE_INFO = 9;
    private static final int VIEW_TYPE_ANIM_SEGMENTED = 10;
    private static final int VIEW_TYPE_DANGER_RESET = 11;

    private RecyclerListView listView;
    private ListAdapter listAdapter;
    private VelvetPreviewView previewView;

    private int rowCount;
    private int previewRow;
    private int presetsRow;
    private int heroShadowRow;
    private int colorsHeaderRow;
    private int accentSwatchesRow;
    private int customHexRow;
    private int materialYouRow;
    private int pureAmoledRow;
    private int liquidGlassRow;
    private int frostedBlurRow;
    private int blurIntensityRow;
    private int colorsShadowRow;

    private int radiiHeaderRow;
    private int avatarRadiusRow;
    private int bubbleRadiusRow;
    private int inputRadiusRow;
    private int cardRadiusRow;
    private int fabRadiusRow;
    private int radiiShadowRow;

    private int animHeaderRow;
    private int typingAnimRow;
    private int sendAnimRow;
    private int listAnimRow;
    private int animStyleRow;
    private int animShadowRow;

    private int perksHeaderRow;
    private int localPremiumRow;
    private int hideSponsoredRow;
    private int unlockIconsRow;
    private int appIconsStripRow;
    private int hideUpsellsRow;
    private int perksShadowRow;

    private int resetRow;
    private int footerInfoRow;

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
                fragmentView.invalidate();
            }
            VelvetGlassWidgets.styleGlassActionBar(actionBar, getParentActivity());
            if (previewView != null) {
                previewView.invalidate();
            }
            if (listView != null) {
                listView.getRecycledViewPool().clear();
                listView.invalidateItemDecorations();
                listView.invalidate();
            }
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        }
    }

    private void updateRows() {
        rowCount = 0;
        previewRow = rowCount++;
        presetsRow = rowCount++;
        heroShadowRow = rowCount++;

        colorsHeaderRow = rowCount++;
        accentSwatchesRow = rowCount++;
        customHexRow = rowCount++;
        materialYouRow = rowCount++;
        pureAmoledRow = rowCount++;
        liquidGlassRow = rowCount++;
        frostedBlurRow = rowCount++;
        blurIntensityRow = rowCount++;
        colorsShadowRow = rowCount++;

        radiiHeaderRow = rowCount++;
        avatarRadiusRow = rowCount++;
        bubbleRadiusRow = rowCount++;
        inputRadiusRow = rowCount++;
        cardRadiusRow = rowCount++;
        fabRadiusRow = rowCount++;
        radiiShadowRow = rowCount++;

        animHeaderRow = rowCount++;
        typingAnimRow = rowCount++;
        sendAnimRow = rowCount++;
        listAnimRow = rowCount++;
        animStyleRow = rowCount++;
        animShadowRow = rowCount++;

        perksHeaderRow = rowCount++;
        localPremiumRow = rowCount++;
        hideSponsoredRow = rowCount++;
        unlockIconsRow = rowCount++;
        appIconsStripRow = rowCount++;
        hideUpsellsRow = rowCount++;
        perksShadowRow = rowCount++;

        resetRow = rowCount++;
        footerInfoRow = rowCount++;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString(R.string.VelvetDesignTitle));
        VelvetGlassWidgets.styleGlassActionBar(actionBar, context);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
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
        listView.setSections(true);
        listAdapter = new ListAdapter(context);
        listView.setAdapter(listAdapter);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.post(() -> VelvetAnimationEngine.animateListEntrance(listView));

        listView.setOnItemClickListener((view, position) -> {
            if (getParentActivity() == null) {
                return;
            }
            if (position == customHexRow) {
                showCustomHexDialog(context);
            } else if (position == materialYouRow) {
                if (!VelvetThemeEngine.isMaterialYouSupported()) {
                    BulletinFactory.of(this).createErrorBulletin(
                            LocaleController.getString(R.string.VelvetMaterialYouUnsupported)
                    ).show();
                    return;
                }
                VelvetConfig.materialYouEnabled = !VelvetConfig.materialYouEnabled;
                if (VelvetConfig.materialYouEnabled) {
                    VelvetConfig.customAccentEnabled = true;
                }
                VelvetConfig.designPreset = VelvetConfig.PRESET_CUSTOM;
                persistAndApply(context, true);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.materialYouEnabled);
                }
            } else if (position == pureAmoledRow) {
                VelvetConfig.pureAmoledEnabled = !VelvetConfig.pureAmoledEnabled;
                VelvetConfig.designPreset = VelvetConfig.PRESET_CUSTOM;
                persistAndApply(context, true);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.pureAmoledEnabled);
                }
            } else if (position == liquidGlassRow) {
                VelvetConfig.liquidGlassEnabled = !VelvetConfig.liquidGlassEnabled;
                if (VelvetConfig.liquidGlassEnabled) {
                    VelvetConfig.frostedBlurEnabled = true;
                }
                VelvetConfig.designPreset = VelvetConfig.PRESET_CUSTOM;
                VelvetConfig.saveConfig();
                VelvetThemeEngine.applyGeometryAndBlur(context);
                if (fragmentView != null) {
                    fragmentView.invalidate();
                }
                if (previewView != null) {
                    previewView.invalidate();
                }
                if (listView != null) {
                    listView.invalidateItemDecorations();
                    listView.invalidate();
                }
                listAdapter.notifyDataSetChanged();
            } else if (position == frostedBlurRow) {
                VelvetConfig.frostedBlurEnabled = !VelvetConfig.frostedBlurEnabled;
                VelvetConfig.designPreset = VelvetConfig.PRESET_CUSTOM;
                VelvetConfig.saveConfig();
                VelvetThemeEngine.applyGeometryAndBlur(context);
                if (fragmentView != null) {
                    fragmentView.invalidate();
                }
                if (previewView != null) {
                    previewView.invalidate();
                }
                if (listView != null) {
                    listView.invalidateItemDecorations();
                    listView.invalidate();
                }
                listAdapter.notifyDataSetChanged();
            } else if (position == typingAnimRow) {
                VelvetConfig.typingSpringAnimation = !VelvetConfig.typingSpringAnimation;
                persistAndApply(context, false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.typingSpringAnimation);
                }
            } else if (position == sendAnimRow) {
                VelvetConfig.sendBounceAnimation = !VelvetConfig.sendBounceAnimation;
                persistAndApply(context, false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.sendBounceAnimation);
                }
                if (VelvetConfig.sendBounceAnimation && previewView != null) {
                    VelvetAnimationEngine.animateSendBounce(previewView, null);
                }
            } else if (position == listAnimRow) {
                VelvetConfig.listEntranceAnimation = !VelvetConfig.listEntranceAnimation;
                persistAndApply(context, false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.listEntranceAnimation);
                }
            } else if (position == localPremiumRow) {
                VelvetConfig.localPremiumEnabled = !VelvetConfig.localPremiumEnabled;
                persistAndApply(context, false);
                UserConfig uc = UserConfig.getInstance(currentAccount);
                org.telegram.tgnet.TLRPC.User self = uc.getCurrentUser();
                if (self != null && !uc.isRealPremium()) {
                    int nowSec = getConnectionsManager().getCurrentTime();
                    VelvetConfig.syncLocalEmojiStatusOnToggle(self, false, nowSec);
                    org.telegram.tgnet.TLRPC.User cached = getMessagesController().getUser(self.id);
                    if (cached != null && cached != self) {
                        VelvetConfig.syncLocalEmojiStatusOnToggle(cached, false, nowSec);
                    }
                    uc.saveConfig(true);
                    NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.userEmojiStatusUpdated, self);
                }
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.localPremiumEnabled);
                }
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.currentUserPremiumStatusChanged);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, org.telegram.messenger.MessagesController.UPDATE_MASK_EMOJI_STATUS);
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.mainUserInfoChanged);
                listAdapter.notifyItemChanged(appIconsStripRow);
            } else if (position == hideSponsoredRow) {
                VelvetConfig.hideSponsoredMessages = !VelvetConfig.hideSponsoredMessages;
                persistAndApply(context, false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.hideSponsoredMessages);
                }
            } else if (position == unlockIconsRow) {
                VelvetConfig.unlockAllAppIcons = !VelvetConfig.unlockAllAppIcons;
                persistAndApply(context, false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.unlockAllAppIcons);
                }
                listAdapter.notifyItemChanged(appIconsStripRow);
            } else if (position == hideUpsellsRow) {
                VelvetConfig.hidePremiumUpsells = !VelvetConfig.hidePremiumUpsells;
                persistAndApply(context, false);
                if (view instanceof TextCheckCell) {
                    ((TextCheckCell) view).setChecked(VelvetConfig.hidePremiumUpsells);
                }
            }
        });

        return fragmentView;
    }

    private void persistAndApply(Context context, boolean refreshTheme) {
        VelvetConfig.saveConfig();
        if (previewView != null) {
            previewView.invalidate();
        }
        if (refreshTheme) {
            VelvetThemeEngine.applyAndRefresh(context);
        }
    }

    private void showCustomHexDialog(Context context) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(LocaleController.getString(R.string.VelvetCustomHexColor));

        EditText editText = new EditText(context);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editText.setSingleLine(true);
        editText.setHint("#8B5CF6");
        editText.setText(VelvetColorMath.toHexString(VelvetConfig.customAccentColor));
        editText.setSelection(editText.getText().length());
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        editText.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));

        FrameLayout container = new FrameLayout(context);
        container.setPadding(dp(22), dp(8), dp(22), dp(4));
        container.addView(editText, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        builder.setView(container);

        builder.setPositiveButton(LocaleController.getString(R.string.Save), (dialog, which) -> {
            String raw = editText.getText() != null ? editText.getText().toString() : "";
            Integer parsed = VelvetColorMath.parseHexColorOrNull(raw);
            if (parsed == null) {
                BulletinFactory.of(this).createErrorBulletin(
                        LocaleController.getString(R.string.VelvetInvalidHexColor)
                ).show();
                return;
            }
            VelvetConfig.setCustomAccentColor(parsed);
            persistAndApply(context, true);
            listAdapter.notifyDataSetChanged();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showResetConfirmation(Context context) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(LocaleController.getString(R.string.VelvetResetDefaults));
        builder.setMessage(LocaleController.getString(R.string.VelvetResetDefaultsConfirm));
        builder.setPositiveButton(LocaleController.getString(R.string.Reset), (dialog, which) -> {
            VelvetConfig.resetDefaults();
            VelvetThemeEngine.applyAndRefresh(context);
            listAdapter.notifyDataSetChanged();
            BulletinFactory.of(this).createSimpleBulletin(
                    R.raw.done,
                    LocaleController.getString(R.string.VelvetResetDone)
            ).show();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        showDialog(builder.create());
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
            return pos == customHexRow
                    || pos == materialYouRow
                    || pos == pureAmoledRow
                    || pos == liquidGlassRow
                    || pos == frostedBlurRow
                    || pos == typingAnimRow
                    || pos == sendAnimRow
                    || pos == listAnimRow
                    || pos == localPremiumRow
                    || pos == hideSponsoredRow
                    || pos == unlockIconsRow
                    || pos == hideUpsellsRow;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == previewRow) {
                return VIEW_TYPE_PREVIEW;
            } else if (position == presetsRow) {
                return VIEW_TYPE_PRESETS;
            } else if (position == colorsHeaderRow || position == radiiHeaderRow
                    || position == animHeaderRow || position == perksHeaderRow) {
                return VIEW_TYPE_HEADER;
            } else if (position == accentSwatchesRow) {
                return VIEW_TYPE_SWATCHES;
            } else if (position == blurIntensityRow || position == avatarRadiusRow
                    || position == bubbleRadiusRow || position == inputRadiusRow
                    || position == cardRadiusRow || position == fabRadiusRow) {
                return VIEW_TYPE_SLIDER;
            } else if (position == animStyleRow) {
                return VIEW_TYPE_ANIM_SEGMENTED;
            } else if (position == resetRow) {
                return VIEW_TYPE_DANGER_RESET;
            } else if (position == customHexRow) {
                return VIEW_TYPE_SETTINGS;
            } else if (position == appIconsStripRow) {
                return VIEW_TYPE_ICONS;
            } else if (position == heroShadowRow || position == colorsShadowRow || position == radiiShadowRow
                    || position == animShadowRow || position == perksShadowRow) {
                return VIEW_TYPE_SHADOW;
            } else if (position == footerInfoRow) {
                return VIEW_TYPE_INFO;
            }
            return VIEW_TYPE_CHECK;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case VIEW_TYPE_PREVIEW:
                    previewView = new VelvetPreviewView(mContext);
                    previewView.setTag(RecyclerListView.TAG_NOT_SECTION);
                    previewView.setBackgroundColor(Color.TRANSPARENT);
                    view = previewView;
                    break;
                case VIEW_TYPE_PRESETS:
                    view = new PresetsStripView(mContext);
                    view.setTag(RecyclerListView.TAG_NOT_SECTION);
                    break;
                case VIEW_TYPE_HEADER:
                    view = new HeaderCell(mContext);
                    view.setBackgroundColor(Color.TRANSPARENT);
                    break;
                case VIEW_TYPE_SWATCHES:
                    view = new AccentSwatchesView(mContext);
                    break;
                case VIEW_TYPE_SLIDER:
                    view = new VelvetSliderCell(mContext);
                    break;
                case VIEW_TYPE_SETTINGS:
                    view = new TextSettingsCell(mContext);
                    view.setBackgroundColor(Color.TRANSPARENT);
                    break;
                case VIEW_TYPE_ANIM_SEGMENTED:
                    view = new AnimationSegmentedCell(mContext);
                    view.setBackgroundColor(Color.TRANSPARENT);
                    break;
                case VIEW_TYPE_DANGER_RESET:
                    view = new VelvetGlassWidgets.DangerGlassButtonCell(mContext);
                    view.setTag(RecyclerListView.TAG_NOT_SECTION);
                    view.setBackgroundColor(Color.TRANSPARENT);
                    break;
                case VIEW_TYPE_ICONS:
                    view = new AppIconsStripView(mContext);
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
            if (viewType == VIEW_TYPE_PREVIEW) {
                holder.itemView.setBackgroundColor(Color.TRANSPARENT);
                holder.itemView.invalidate();
            } else if (viewType == VIEW_TYPE_PRESETS) {
                ((PresetsStripView) holder.itemView).refresh();
            } else if (viewType == VIEW_TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader));
                if (position == colorsHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetSectionColors));
                } else if (position == radiiHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetSectionRadii));
                } else if (position == animHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetSectionAnimations));
                } else if (position == perksHeaderRow) {
                    cell.setText(LocaleController.getString(R.string.VelvetSectionPerks));
                }
            } else if (viewType == VIEW_TYPE_SWATCHES) {
                ((AccentSwatchesView) holder.itemView).refresh();
            } else if (viewType == VIEW_TYPE_SLIDER) {
                VelvetSliderCell slider = (VelvetSliderCell) holder.itemView;
                Runnable commitGeometry = () -> {
                    VelvetConfig.saveConfig();
                    VelvetThemeEngine.applyGeometryAndBlur(mContext);
                    if (listView != null) {
                        listView.invalidate();
                    }
                };
                if (position == blurIntensityRow) {
                    slider.bind(
                            LocaleController.getString(R.string.VelvetBlurIntensity),
                            VelvetConfig.MIN_BLUR_INTENSITY,
                            VelvetConfig.MAX_BLUR_INTENSITY,
                            VelvetConfig.blurIntensity,
                            "%",
                            false,
                            val -> {
                                VelvetConfig.setBlurIntensity(val);
                                if (previewView != null) {
                                    previewView.invalidate();
                                }
                            },
                            commitGeometry
                    );
                } else if (position == avatarRadiusRow) {
                    slider.bind(
                            LocaleController.getString(R.string.VelvetAvatarRadius),
                            VelvetConfig.MIN_AVATAR_RADIUS_DP,
                            VelvetConfig.MAX_AVATAR_RADIUS_DP,
                            VelvetConfig.avatarRadiusDp,
                            " dp",
                            true,
                            val -> {
                                VelvetConfig.setAvatarRadiusDp(val);
                                if (previewView != null) {
                                    previewView.invalidate();
                                }
                            },
                            commitGeometry
                    );
                } else if (position == bubbleRadiusRow) {
                    slider.bind(
                            LocaleController.getString(R.string.VelvetBubbleRadius),
                            VelvetConfig.MIN_BUBBLE_RADIUS_DP,
                            VelvetConfig.MAX_BUBBLE_RADIUS_DP,
                            VelvetConfig.bubbleRadiusDp,
                            " dp",
                            true,
                            val -> {
                                VelvetConfig.setBubbleRadiusDp(val);
                                if (previewView != null) {
                                    previewView.invalidate();
                                }
                            },
                            commitGeometry
                    );
                } else if (position == inputRadiusRow) {
                    slider.bind(
                            LocaleController.getString(R.string.VelvetInputRadius),
                            VelvetConfig.MIN_INPUT_RADIUS_DP,
                            VelvetConfig.MAX_INPUT_RADIUS_DP,
                            VelvetConfig.inputBarRadiusDp,
                            " dp",
                            true,
                            val -> {
                                VelvetConfig.setInputBarRadiusDp(val);
                                if (previewView != null) {
                                    previewView.invalidate();
                                }
                            },
                            commitGeometry
                    );
                } else if (position == cardRadiusRow) {
                    slider.bind(
                            LocaleController.getString(R.string.VelvetCardRadius),
                            VelvetConfig.MIN_CARD_RADIUS_DP,
                            VelvetConfig.MAX_CARD_RADIUS_DP,
                            VelvetConfig.cardRadiusDp,
                            " dp",
                            true,
                            val -> {
                                VelvetConfig.setCardRadiusDp(val);
                                if (previewView != null) {
                                    previewView.invalidate();
                                }
                                if (listView != null) {
                                    listView.invalidate();
                                }
                            },
                            commitGeometry
                    );
                } else if (position == fabRadiusRow) {
                    slider.bind(
                            LocaleController.getString(R.string.VelvetFabRadius),
                            VelvetConfig.MIN_FAB_RADIUS_DP,
                            VelvetConfig.MAX_FAB_RADIUS_DP,
                            VelvetConfig.fabRadiusDp,
                            " dp",
                            false,
                            val -> {
                                VelvetConfig.setFabRadiusDp(val);
                                if (previewView != null) {
                                    previewView.invalidate();
                                }
                            },
                            commitGeometry
                    );
                }
            } else if (viewType == VIEW_TYPE_SETTINGS) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                if (position == customHexRow) {
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                    cell.getValueTextView().setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
                    cell.getValueTextView().setTypeface(Typeface.MONOSPACE);
                    cell.setTextAndValue(
                            LocaleController.getString(R.string.VelvetCustomHexColor),
                            VelvetColorMath.toHexString(VelvetConfig.customAccentColor),
                            true
                    );
                }
            } else if (viewType == VIEW_TYPE_ANIM_SEGMENTED) {
                ((AnimationSegmentedCell) holder.itemView).bind();
            } else if (viewType == VIEW_TYPE_DANGER_RESET) {
                ((VelvetGlassWidgets.DangerGlassButtonCell) holder.itemView).bind(
                        LocaleController.getString(R.string.VelvetResetDefaults),
                        v -> showResetConfirmation(mContext)
                );
            } else if (viewType == VIEW_TYPE_ICONS) {
                ((AppIconsStripView) holder.itemView).refresh();
            } else if (viewType == VIEW_TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                cell.setBackgroundColor(Color.TRANSPARENT);
                if (position == materialYouRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetMaterialYou),
                            LocaleController.getString(R.string.VelvetMaterialYouDesc),
                            VelvetConfig.materialYouEnabled,
                            true,
                            true
                    );
                } else if (position == pureAmoledRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetPureAmoled),
                            LocaleController.getString(R.string.VelvetPureAmoledDesc),
                            VelvetConfig.pureAmoledEnabled,
                            true,
                            true
                    );
                } else if (position == liquidGlassRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetLiquidGlass),
                            LocaleController.getString(R.string.VelvetLiquidGlassDesc),
                            VelvetConfig.liquidGlassEnabled,
                            true,
                            true
                    );
                } else if (position == frostedBlurRow) {
                    cell.setTextAndCheck(
                            LocaleController.getString(R.string.VelvetFrostedBlur),
                            VelvetConfig.frostedBlurEnabled,
                            true
                    );
                } else if (position == typingAnimRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetTypingSpring),
                            LocaleController.getString(R.string.VelvetTypingSpringDesc),
                            VelvetConfig.typingSpringAnimation,
                            true,
                            true
                    );
                } else if (position == sendAnimRow) {
                    cell.setTextAndCheck(
                            LocaleController.getString(R.string.VelvetSendBounce),
                            VelvetConfig.sendBounceAnimation,
                            true
                    );
                } else if (position == listAnimRow) {
                    cell.setTextAndCheck(
                            LocaleController.getString(R.string.VelvetListEntrance),
                            VelvetConfig.listEntranceAnimation,
                            true
                    );
                } else if (position == localPremiumRow) {
                    cell.setTextAndValueAndCheck(
                            LocaleController.getString(R.string.VelvetLocalPremium),
                            LocaleController.getString(R.string.VelvetLocalPremiumDesc),
                            VelvetConfig.localPremiumEnabled,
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
                }
            } else if (viewType == VIEW_TYPE_INFO) {
                TextInfoPrivacyCell info = (TextInfoPrivacyCell) holder.itemView;
                info.setText(LocaleController.getString(R.string.VelvetDesignFooter));
            }
        }
    }

    private interface IntConsumer {
        void accept(int value);
    }

    /**
     * Horizontal pill strip for 1-tap VelvetGram design presets.
     */
    private class PresetsStripView extends HorizontalScrollView {
        private final LinearLayout row;

        PresetsStripView(Context context) {
            super(context);
            setHorizontalScrollBarEnabled(false);
            row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(12), dp(6), dp(12), dp(4));
            addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            refresh();
        }

        void refresh() {
            setBackgroundColor(Color.TRANSPARENT);
            row.removeAllViews();
            int[] presets = new int[] {
                    VelvetConfig.PRESET_VELVET_NOIR,
                    VelvetConfig.PRESET_AMOLED_PEARL,
                    VelvetConfig.PRESET_AMETHYST_GLASS,
                    VelvetConfig.PRESET_PURE_OLED_NEON,
                    VelvetConfig.PRESET_MATERIAL_YOU,
                    VelvetConfig.PRESET_MINIMAL_SOFT,
                    VelvetConfig.PRESET_STOCK
            };
            int[] names = new int[] {
                    R.string.VelvetPresetNoir,
                    R.string.VelvetPresetAmoledPearl,
                    R.string.VelvetPresetAmethyst,
                    R.string.VelvetPresetOled,
                    R.string.VelvetPresetMaterialYou,
                    R.string.VelvetPresetMinimal,
                    R.string.VelvetPresetStock
            };
            int[][] dotColors = new int[][] {
                    { 0xFF8B5CF6, 0xFF181824 },
                    { 0xFFE2E8F0, 0xFF000000 },
                    { 0xFFA855F7, 0xFF231938 },
                    { 0xFF6366F1, 0xFF000000 },
                    { 0xFF38BDF8, 0xFF1E293B },
                    { 0xFFEC4899, 0xFF281A2B },
                    { 0xFF3390EC, 0xFF1D2733 }
            };
            boolean isDark = Theme.isCurrentThemeDark();
            int activeAccent = VelvetThemeEngine.resolveEffectiveAccent(getContext(), isDark);
            int textOnAccent = VelvetColorMath.deriveTextOnAccent(activeAccent);

            for (int i = 0; i < presets.length; i++) {
                final int presetId = presets[i];
                boolean selected = VelvetConfig.designPreset == presetId;

                LinearLayout chip = new LinearLayout(getContext());
                chip.setOrientation(LinearLayout.HORIZONTAL);
                chip.setGravity(Gravity.CENTER_VERTICAL);
                chip.setPadding(dp(11), dp(8), dp(14), dp(8));

                DualToneDot dot = new DualToneDot(getContext(), dotColors[i][0], dotColors[i][1], selected);
                LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(14), dp(14));
                dotLp.rightMargin = dp(7);
                chip.addView(dot, dotLp);

                TextView label = new TextView(getContext());
                label.setText(LocaleController.getString(names[i]));
                label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
                label.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
                label.setTextColor(selected ? textOnAccent : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                chip.addView(label);

                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(18));
                if (selected) {
                    bg.setColor(activeAccent);
                    bg.setStroke(dp(1), 0x55FFFFFF);
                } else {
                    bg.setColor(isDark ? 0x1EFFFFFF : 0xCCFFFFFF);
                    bg.setStroke(dp(1), isDark ? 0x26FFFFFF : 0x1E000000);
                }
                chip.setBackground(bg);

                chip.setOnClickListener(v -> {
                    VelvetConfig.applyPresetValues(presetId);
                    persistAndApply(getContext(), true);
                    VelvetAnimationEngine.animateSendBounce(previewView, null);
                });

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                if (i < presets.length - 1) {
                    lp.rightMargin = dp(8);
                }
                row.addView(chip, lp);
            }
        }
    }

    private static class DualToneDot extends View {
        private final Paint primaryPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint secondaryPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.RectF arcRect = new android.graphics.RectF();

        DualToneDot(Context context, int c1, int c2, boolean selected) {
            super(context);
            primaryPaint.setColor(c1);
            secondaryPaint.setColor(c2);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(1f));
            borderPaint.setColor(selected ? 0xAAFFFFFF : 0x44FFFFFF);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float r = Math.min(getWidth(), getHeight()) / 2f - dp(0.8f);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            arcRect.set(cx - r, cy - r, cx + r, cy + r);
            canvas.drawArc(arcRect, -135f, 180f, true, primaryPaint);
            canvas.drawArc(arcRect, 45f, 180f, true, secondaryPaint);
            canvas.drawCircle(cx, cy, r, borderPaint);
        }
    }

    /**
     * Inline 4-option iOS/VisionOS segmented control for Animation Physics style.
     */
    private class AnimationSegmentedCell extends LinearLayout {
        private final TextView titleView;
        private final VelvetGlassWidgets.GlassSegmentedControl segmentedControl;

        AnimationSegmentedCell(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(dp(20), dp(12), dp(20), dp(16));

            titleView = new TextView(context);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
            addView(titleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

            segmentedControl = new VelvetGlassWidgets.GlassSegmentedControl(context, 4);
            addView(segmentedControl, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 42));
        }

        void bind() {
            boolean isDark = Theme.isCurrentThemeDark();
            int accent = VelvetThemeEngine.resolveEffectiveAccent(getContext(), isDark);
            titleView.setText(LocaleController.getString(R.string.VelvetAnimStyle));
            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            String[] labels = new String[] {
                    LocaleController.getString(R.string.VelvetAnimOff),
                    LocaleController.getString(R.string.VelvetAnimSubtle),
                    LocaleController.getString(R.string.VelvetAnimSpringShort),
                    LocaleController.getString(R.string.VelvetAnimBouncy)
            };
            segmentedControl.configure(labels, VelvetConfig.animationStyle, accent, isDark, index -> {
                VelvetConfig.animationStyle = index;
                persistAndApply(getContext(), false);
                if (previewView != null && index != VelvetConfig.ANIM_OFF) {
                    VelvetAnimationEngine.animateSendBounce(previewView, null);
                }
            });
        }
    }

    /**
     * Interactive designer accent swatch strip.
     */
    private class AccentSwatchesView extends HorizontalScrollView {
        private final LinearLayout row;

        AccentSwatchesView(Context context) {
            super(context);
            setHorizontalScrollBarEnabled(false);
            row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(16), dp(8), dp(16), dp(12));
            addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            refresh();
        }

        void refresh() {
            setBackgroundColor(Color.TRANSPARENT);
            row.removeAllViews();
            int[] swatches = VelvetConfig.ACCENT_SWATCHES;
            for (int i = 0; i < swatches.length; i++) {
                int swatchColor = swatches[i];
                boolean selected = VelvetConfig.customAccentEnabled
                        && !VelvetConfig.materialYouEnabled
                        && VelvetConfig.customAccentColor == swatchColor;
                SwatchDot dot = new SwatchDot(getContext(), swatchColor, selected);
                dot.setOnClickListener(v -> {
                    VelvetConfig.setCustomAccentColor(swatchColor);
                    persistAndApply(getContext(), true);
                    VelvetAnimationEngine.animateSendBounce(previewView, null);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(40));
                if (i < swatches.length - 1) {
                    lp.rightMargin = dp(10);
                }
                row.addView(dot, lp);
            }
        }
    }

    private static class SwatchDot extends View {
        private final int color;
        private final boolean selected;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        SwatchDot(Context context, int color, boolean selected) {
            super(context);
            this.color = color;
            this.selected = selected;
            fillPaint.setColor(color);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(2.5f));
            ringPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float maxR = Math.min(cx, cy) - dp(2);
            if (selected) {
                canvas.drawCircle(cx, cy, maxR, ringPaint);
                canvas.drawCircle(cx, cy, maxR - dp(4), fillPaint);
            } else {
                canvas.drawCircle(cx, cy, maxR - dp(2), fillPaint);
            }
        }
    }

    /**
     * Smooth numeric iOS Liquid Glass slider cell with monospace tabular-nums pill readout.
     */
    private static class VelvetSliderCell extends LinearLayout {
        private final TextView titleView;
        private final TextView valueBadge;
        private final VelvetGlassWidgets.GlassSliderView glassSlider;
        private final View dividerView;

        VelvetSliderCell(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(dp(20), dp(12), dp(20), 0);

            LinearLayout headerRow = new LinearLayout(context);
            headerRow.setOrientation(HORIZONTAL);
            headerRow.setGravity(Gravity.CENTER_VERTICAL);

            titleView = new TextView(context);
            titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f);
            headerRow.addView(titleView, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            valueBadge = new TextView(context);
            valueBadge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            valueBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            valueBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
            headerRow.addView(valueBadge, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            glassSlider = new VelvetGlassWidgets.GlassSliderView(context);
            LayoutParams sbLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
            sbLp.topMargin = dp(4);
            sbLp.bottomMargin = dp(8);
            addView(glassSlider, sbLp);

            dividerView = new View(context);
            addView(dividerView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1));
        }

        void bind(String title, int min, int max, int current, String suffix, boolean showDivider, IntConsumer onChange, Runnable onCommit) {
            setBackgroundColor(Color.TRANSPARENT);
            boolean isDark = Theme.isCurrentThemeDark();
            titleView.setText(title);
            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));

            int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
            valueBadge.setText(current + suffix);
            valueBadge.setTextColor(accent);
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setCornerRadius(dp(10));
            badgeBg.setColor(VelvetColorMath.withAlpha(accent, isDark ? 0x26 : 0x1A));
            badgeBg.setStroke(dp(1), VelvetColorMath.withAlpha(accent, isDark ? 0x48 : 0x30));
            valueBadge.setBackground(badgeBg);

            dividerView.setBackgroundColor(isDark ? 0x10FFFFFF : Theme.getColor(Theme.key_divider));
            dividerView.setVisibility(showDivider ? VISIBLE : GONE);

            glassSlider.configure(min, max, current, accent, isDark, new VelvetGlassWidgets.GlassSliderView.Listener() {
                @Override
                public void onChanged(int value) {
                    valueBadge.setText(value + suffix);
                    if (onChange != null) {
                        onChange.accept(value);
                    }
                }

                @Override
                public void onCommit(int value) {
                    valueBadge.setText(value + suffix);
                    if (onCommit != null) {
                        onCommit.run();
                    }
                }
            });
        }
    }

    private static final ViewOutlineProvider APP_ICON_OUTLINE_PROVIDER = new ViewOutlineProvider() {
        @Override
        public void getOutline(View view, Outline outline) {
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(12));
        }
    };

    /**
     * Built-in launcher icon switcher (works locally without requiring Telegram Premium).
     */
    private class AppIconsStripView extends HorizontalScrollView {
        private final LinearLayout row;

        AppIconsStripView(Context context) {
            super(context);
            setHorizontalScrollBarEnabled(false);
            row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(16), dp(8), dp(16), dp(14));
            addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            refresh();
        }

        void refresh() {
            setBackgroundColor(Color.TRANSPARENT);
            row.removeAllViews();
            int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);

            LauncherIconController.LauncherIcon[] icons = LauncherIconController.LauncherIcon.values();
            for (int i = 0; i < icons.length; i++) {
                final int iconIndex = i;
                final LauncherIconController.LauncherIcon icon = icons[i];
                boolean active = LauncherIconController.isEnabled(icon);
                boolean locked = icon.premium && !UserConfig.hasPremiumOnAccounts() && !VelvetConfig.unlockAllAppIcons;
                LinearLayout item = new LinearLayout(getContext());
                item.setOrientation(LinearLayout.VERTICAL);
                item.setGravity(Gravity.CENTER_HORIZONTAL);
                item.setPadding(dp(8), dp(8), dp(8), dp(8));
                item.setAlpha(locked ? 0.55f : 1.0f);

                boolean isDark = Theme.isCurrentThemeDark();
                GradientDrawable cardBg = new GradientDrawable();
                cardBg.setCornerRadius(dp(16));
                if (active) {
                    cardBg.setColor(VelvetColorMath.withAlpha(accent, isDark ? 0x30 : 0x20));
                    cardBg.setStroke(dp(1.8f), accent);
                } else {
                    cardBg.setColor(isDark ? 0x10FFFFFF : 0x0A000000);
                    cardBg.setStroke(dp(1), isDark ? 0x1AFFFFFF : 0x12000000);
                }
                item.setBackground(cardBg);

                FrameLayout iconContainer = new FrameLayout(getContext());
                FrameLayout iconFrame = new FrameLayout(getContext());
                iconFrame.setBackgroundResource(icon.background);
                iconFrame.setOutlineProvider(APP_ICON_OUTLINE_PROVIDER);
                iconFrame.setClipToOutline(true);
                ImageView fg = new ImageView(getContext());
                fg.setImageResource(icon.foreground);
                fg.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iconFrame.addView(fg, LayoutHelper.createFrame(48, 48, Gravity.CENTER));
                iconContainer.addView(iconFrame, LayoutHelper.createFrame(48, 48, Gravity.CENTER));
                if (locked) {
                    ImageView lockIcon = new ImageView(getContext());
                    lockIcon.setImageResource(R.drawable.msg_mini_premiumlock);
                    iconContainer.addView(lockIcon, LayoutHelper.createFrame(16, 16, Gravity.END | Gravity.BOTTOM, 0, 0, 2, 2));
                }
                item.addView(iconContainer, LayoutHelper.createLinear(48, 48));

                TextView label = new TextView(getContext());
                label.setText(LocaleController.getString(icon.title));
                label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
                label.setTextColor(active ? accent : Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                );
                labelLp.topMargin = dp(5);
                item.addView(label, labelLp);

                item.setOnClickListener(v -> {
                    if (locked) {
                        showDialog(new PremiumFeatureBottomSheet(
                                VelvetDesignActivity.this,
                                PremiumPreviewFragment.PREMIUM_FEATURE_APPLICATION_ICONS,
                                true
                        ));
                        return;
                    }
                    LauncherIconController.setIcon(icon);
                    refresh();
                    View bounceTarget = iconIndex < row.getChildCount() ? row.getChildAt(iconIndex) : null;
                    VelvetAnimationEngine.animateSendBounce(bounceTarget, null);
                    BulletinFactory.of(VelvetDesignActivity.this).createSimpleBulletin(
                            R.raw.done,
                            LocaleController.formatString(R.string.AppIconChangedTo, LocaleController.getString(icon.title))
                    ).show();
                });

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(74), ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i < icons.length - 1) {
                    lp.rightMargin = dp(6);
                }
                row.addView(item, lp);
            }
        }
    }
}
