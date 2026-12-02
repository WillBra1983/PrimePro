#import "PPFUnityHost.h"
#import <UIKit/UIKit.h>
#import <UnityFramework/UnityFramework.h>

@interface PPFUnityHost : NSObject<UnityFrameworkListener>
@property(nonatomic,strong) UnityFramework *framework;
@property(nonatomic,strong) UIWindow *nativeWindow;
@property(nonatomic,strong) UIButton *backButton;
@property(nonatomic,assign) BOOL loaded;
@end

@implementation PPFUnityHost
+ (instancetype)shared
{
    static PPFUnityHost *host;static dispatch_once_t once;
    dispatch_once(&once,^{
        host=[PPFUnityHost new];
        NSNotificationCenter *events=NSNotificationCenter.defaultCenter;
        [events addObserver:host selector:@selector(didBecomeActive:) name:UIApplicationDidBecomeActiveNotification object:nil];
        [events addObserver:host selector:@selector(willResignActive:) name:UIApplicationWillResignActiveNotification object:nil];
        [events addObserver:host selector:@selector(didEnterBackground:) name:UIApplicationDidEnterBackgroundNotification object:nil];
        [events addObserver:host selector:@selector(willEnterForeground:) name:UIApplicationWillEnterForegroundNotification object:nil];
    });return host;
}
- (void)didBecomeActive:(NSNotification *)note { if(self.loaded)[self.framework.appController applicationDidBecomeActive:UIApplication.sharedApplication]; }
- (void)willResignActive:(NSNotification *)note { if(self.loaded)[self.framework.appController applicationWillResignActive:UIApplication.sharedApplication]; }
- (void)didEnterBackground:(NSNotification *)note { if(self.loaded)[self.framework.appController applicationDidEnterBackground:UIApplication.sharedApplication]; }
- (void)willEnterForeground:(NSNotification *)note { if(self.loaded)[self.framework.appController applicationWillEnterForeground:UIApplication.sharedApplication]; }
- (void)closeUnity
{
    if(self.loaded){self.backButton.enabled=NO;[self.framework unloadApplication];}
}
- (void)unityDidUnload:(NSNotification *)notification
{
    [self.backButton removeFromSuperview];self.backButton=nil;
    self.loaded=NO;
    [self.framework unregisterFrameworkListener:self];
    [self.nativeWindow makeKeyAndVisible];
    [[NSNotificationCenter defaultCenter] postNotificationName:@"PPFUnityReturned" object:nil];
}
- (void)unityDidQuit:(NSNotification *)notification { [self unityDidUnload:notification]; }
- (NSString *)open:(NSString *)entry argc:(int)argc argv:(char **)argv
{
    if(![NSThread isMainThread])return @"Abra a campanha pela tela principal.";
    if(![@[@"city",@"earth",@"space"] containsObject:entry])return @"Entrada 3D inválida.";
    for(UIScene *scene in UIApplication.sharedApplication.connectedScenes)
        if([scene isKindOfClass:UIWindowScene.class])
            for(UIWindow *window in ((UIWindowScene *)scene).windows)
                if(window.isKeyWindow)self.nativeWindow=window;
    self.framework=[UnityFramework getInstance];
    if(!self.framework)return @"UnityFramework não foi incluído nesta versão.";
    [[NSUserDefaults standardUserDefaults] setObject:entry forKey:@"ppf.unity.entry"];
    if(!self.loaded)
    {
        if(!self.framework.appController)
        {
            [self.framework setExecuteHeader:&_mh_execute_header];
            [self.framework setDataBundleId:"com.unity3d.framework"];
        }
        [self.framework registerFrameworkListener:self];
        [self.framework runEmbeddedWithArgc:argc argv:argv appLaunchOpts:nil];
        self.loaded=YES;
    }
    else [self.framework showUnityWindow];
    UIView *root=self.framework.appController.rootView;
    [self.backButton removeFromSuperview];
    self.backButton=[UIButton buttonWithType:UIButtonTypeSystem];
    [self.backButton setTitle:@"Voltar ao app" forState:UIControlStateNormal];
    [self.backButton setTitleColor:UIColor.whiteColor forState:UIControlStateNormal];
    self.backButton.backgroundColor=[UIColor.blackColor colorWithAlphaComponent:.65];
    self.backButton.layer.cornerRadius=7;
    self.backButton.titleLabel.font=[UIFont systemFontOfSize:12 weight:UIFontWeightSemibold];
    self.backButton.frame=CGRectMake((root.bounds.size.width-112)/2,root.safeAreaInsets.top+8,112,30);
    self.backButton.autoresizingMask=UIViewAutoresizingFlexibleLeftMargin|UIViewAutoresizingFlexibleRightMargin;
    [self.backButton addTarget:self action:@selector(closeUnity) forControlEvents:UIControlEventTouchUpInside];
    [root addSubview:self.backButton];
    return nil;
}
@end

NSString *PPFOpenUnity(NSString *entry,int argc,char **argv)
{
    return [[PPFUnityHost shared] open:entry argc:argc argv:argv];
}
