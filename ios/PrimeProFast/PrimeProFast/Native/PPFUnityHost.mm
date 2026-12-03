#import "PPFUnityHost.h"
#import <UIKit/UIKit.h>
#import <UnityFramework/UnityFramework.h>

@interface PPFUnityHost : NSObject<UnityFrameworkListener>
@property(nonatomic,strong) UnityFramework *framework;
@property(nonatomic,strong) UIWindow *nativeWindow;
@property(nonatomic,strong) UIButton *backButton;
@property(nonatomic,assign) BOOL loaded;
@property(nonatomic,assign) BOOL closing;
@property(nonatomic,assign) BOOL ready;
@property(nonatomic,assign) BOOL failed;
@property(nonatomic,assign) NSUInteger launchNumber;
@property(nonatomic,strong) UILabel *statusLabel;
@property(nonatomic,strong) UITextView *errorView;
@property(nonatomic,strong) UIButton *diagnosticButton;
@property(nonatomic,copy) NSString *lastMessage;
@property(nonatomic,assign) BOOL starting;
@property(nonatomic,strong) NSDictionary *pendingRuntimeEvent;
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
        [events addObserver:host selector:@selector(runtimeEvent:) name:@"PPFUnityRuntimeEvent" object:nil];
        [events addObserver:host selector:@selector(unityWindowBecameKey:) name:UIWindowDidBecomeKeyNotification object:nil];
    });return host;
}
- (void)resumeEmbeddedPlayer
{
    if(self.loaded&&!self.closing&&UIApplication.sharedApplication.applicationState==UIApplicationStateActive&&self.framework.appController.window.isKeyWindow)
        [self.framework pause:false];
}
- (void)unityWindowBecameKey:(NSNotification *)note
{
    if(note.object==self.framework.appController.window)[self resumeEmbeddedPlayer];
}
- (void)didBecomeActive:(NSNotification *)note
{
    if(self.loaded&&!self.closing){[self.framework.appController applicationDidBecomeActive:UIApplication.sharedApplication];[self.framework pause:false];}
}
- (void)willResignActive:(NSNotification *)note { if(self.loaded&&!self.closing)[self.framework.appController applicationWillResignActive:UIApplication.sharedApplication]; }
- (void)didEnterBackground:(NSNotification *)note { if(self.loaded&&!self.closing)[self.framework.appController applicationDidEnterBackground:UIApplication.sharedApplication]; }
- (void)willEnterForeground:(NSNotification *)note { if(self.loaded&&!self.closing)[self.framework.appController applicationWillEnterForeground:UIApplication.sharedApplication]; }
- (void)closeUnity
{
    if(self.loaded&&!self.closing){self.closing=YES;self.backButton.enabled=NO;[self.framework unloadApplication];}
}
- (void)copyDiagnostic { UIPasteboard.generalPasteboard.string=self.lastMessage?:@"Sem diagnóstico."; }
- (void)runtimeEvent:(NSNotification *)notification
{
    if(self.closing)return;
    if(!self.loaded)
    {
        if(self.starting&&![self.pendingRuntimeEvent[@"kind"] isEqualToString:@"error"])
            self.pendingRuntimeEvent=notification.userInfo;
        return;
    }
    NSString *kind=notification.userInfo[@"kind"],*message=notification.userInfo[@"message"];
    if([kind isEqualToString:@"error"])
    {
        self.failed=YES;self.ready=NO;self.lastMessage=message;
        self.statusLabel.text=@"Não foi possível iniciar a campanha. Copie o diagnóstico abaixo.";
        self.statusLabel.hidden=NO;
        UIView *root=self.framework.appController.rootView;
        if(!self.errorView)
        {
            self.errorView=[[UITextView alloc] initWithFrame:CGRectMake(24,100,MAX(100,root.bounds.size.width-48),MAX(100,root.bounds.size.height-172))];
            self.errorView.editable=NO;self.errorView.font=[UIFont monospacedSystemFontOfSize:12 weight:UIFontWeightRegular];
            self.errorView.textColor=UIColor.whiteColor;self.errorView.backgroundColor=[UIColor.blackColor colorWithAlphaComponent:.9];
            self.errorView.autoresizingMask=UIViewAutoresizingFlexibleWidth|UIViewAutoresizingFlexibleHeight;
            [root addSubview:self.errorView];
            self.diagnosticButton=[UIButton buttonWithType:UIButtonTypeSystem];
            [self.diagnosticButton setTitle:@"Copiar diagnóstico" forState:UIControlStateNormal];
            self.diagnosticButton.frame=CGRectMake(24,root.bounds.size.height-64,180,36);
            self.diagnosticButton.autoresizingMask=UIViewAutoresizingFlexibleTopMargin;
            [self.diagnosticButton addTarget:self action:@selector(copyDiagnostic) forControlEvents:UIControlEventTouchUpInside];
            [root addSubview:self.diagnosticButton];
        }
        self.errorView.text=message;
    }
    else if([kind isEqualToString:@"ready"]&&!self.failed)
    {self.ready=YES;self.statusLabel.hidden=YES;self.lastMessage=message;}
    else if(!self.ready&&!self.failed)
    {self.lastMessage=message;self.statusLabel.text=message;}
}
- (void)unityDidUnload:(NSNotification *)notification
{
    [self.backButton removeFromSuperview];self.backButton=nil;
    [self.statusLabel removeFromSuperview];self.statusLabel=nil;
    [self.errorView removeFromSuperview];self.errorView=nil;
    [self.diagnosticButton removeFromSuperview];self.diagnosticButton=nil;
    self.loaded=NO;
    self.closing=NO;self.ready=NO;self.failed=NO;
    self.starting=NO;self.pendingRuntimeEvent=nil;
    [self.framework unregisterFrameworkListener:self];
    [self.nativeWindow makeKeyAndVisible];
    [[NSNotificationCenter defaultCenter] postNotificationName:@"PPFUnityReturned" object:nil];
}
- (void)unityDidQuit:(NSNotification *)notification { [self unityDidUnload:notification]; }
- (NSString *)open:(NSString *)entry argc:(int)argc argv:(char **)argv
{
    if(![NSThread isMainThread])return @"Abra a campanha pela tela principal.";
    if(![@[@"campaign",@"city",@"earth",@"space"] containsObject:entry])return @"Entrada 3D inválida.";
    for(UIScene *scene in UIApplication.sharedApplication.connectedScenes)
        if([scene isKindOfClass:UIWindowScene.class])
            for(UIWindow *window in ((UIWindowScene *)scene).windows)
                if(window.isKeyWindow)self.nativeWindow=window;
    self.framework=[UnityFramework getInstance];
    if(!self.framework)return @"UnityFramework não foi incluído nesta versão.";
    [[NSUserDefaults standardUserDefaults] setObject:entry forKey:@"ppf.unity.entry"];
    if(!self.loaded)
    {
        self.closing=NO;self.ready=NO;self.failed=NO;
        self.starting=YES;self.pendingRuntimeEvent=nil;
        if(!self.framework.appController)
        {
            [self.framework setExecuteHeader:&_mh_execute_header];
            [self.framework setDataBundleId:"com.unity3d.framework"];
        }
        [self.framework registerFrameworkListener:self];
        [self.framework runEmbeddedWithArgc:argc argv:argv appLaunchOpts:nil];
        self.loaded=YES;
        self.starting=NO;
    }
    else [self.framework showUnityWindow];
    // The SwiftUI window/scene handover must not leave the embedded player paused.
    [self.framework showUnityWindow];
    if(UIApplication.sharedApplication.applicationState==UIApplicationStateActive)[self.framework pause:false];
    UIView *root=self.framework.appController.rootView;
    [self.statusLabel removeFromSuperview];
    self.statusLabel=[[UILabel alloc] initWithFrame:CGRectMake(24,48,MAX(100,root.bounds.size.width-48),48)];
    self.statusLabel.numberOfLines=2;self.statusLabel.textAlignment=NSTextAlignmentCenter;
    self.statusLabel.font=[UIFont systemFontOfSize:13];self.statusLabel.textColor=UIColor.whiteColor;
    self.statusLabel.backgroundColor=[UIColor.blackColor colorWithAlphaComponent:.65];
    self.statusLabel.text=@"Carregando Prime War…";self.statusLabel.hidden=self.ready;
    self.statusLabel.autoresizingMask=UIViewAutoresizingFlexibleWidth;
    [root addSubview:self.statusLabel];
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
    if(self.pendingRuntimeEvent)
    {
        [self runtimeEvent:[NSNotification notificationWithName:@"PPFUnityRuntimeEvent" object:nil userInfo:self.pendingRuntimeEvent]];
        self.pendingRuntimeEvent=nil;
    }
    NSUInteger launch=++self.launchNumber;
    // UIKit can finish its key-window/orientation transition after runEmbedded returns.
    dispatch_after(dispatch_time(DISPATCH_TIME_NOW,NSEC_PER_SEC/4),dispatch_get_main_queue(),^{
        if(self.launchNumber==launch)[self resumeEmbeddedPlayer];
    });
    dispatch_after(dispatch_time(DISPATCH_TIME_NOW,60*NSEC_PER_SEC),dispatch_get_main_queue(),^{
        if(self.loaded&&!self.closing&&!self.ready&&!self.failed&&self.launchNumber==launch)
        {
            NSString *detail=[NSString stringWithFormat:@"A interface não iniciou em 60 segundos. Última etapa: %@",self.lastMessage?:@"sem resposta do runtime"];
            [self runtimeEvent:[NSNotification notificationWithName:@"PPFUnityRuntimeEvent" object:nil userInfo:@{@"kind":@"error",@"message":detail}]];
        }
    });
    return nil;
}
@end

NSString *PPFOpenUnity(NSString *entry,int argc,char **argv)
{
    return [[PPFUnityHost shared] open:entry argc:argc argv:argv];
}
